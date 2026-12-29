package com.englishplatform.application.scheduling

import com.englishplatform.domain.scheduling.LessonRepository
import com.englishplatform.domain.scheduling.LessonSession
import com.englishplatform.domain.scheduling.LessonSessionFactory
import com.englishplatform.domain.scheduling.RecurrenceRule
import com.englishplatform.domain.scheduling.SchedulingValidationChain
import com.englishplatform.domain.scheduling.SchedulingValidationContext
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.CreditBalanceAdjustedEvent
import com.englishplatform.domain.shared.DateTimeConverter
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainEventPublisher
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.LessonScheduledEvent
import com.englishplatform.domain.shared.TimeInterval
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.domain.student.StudentRepository
import java.time.Instant
import java.util.UUID

class ScheduleLessonUseCase(
    private val studentRepository: StudentRepository,
    private val contractRepository: ContractRepository,
    private val lessonRepository: LessonRepository,
    private val validationChain: SchedulingValidationChain,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
    private val eventPublisher: DomainEventPublisher,
) {
    fun scheduleSingle(command: ScheduleSingleLessonCommand): DomainResult<LessonSession> {
        if (command.durationMinutes <= 0L) {
            return DomainError.ValidationError("durationMinutes", "Duration must be positive").asFailure()
        }
        val interval = TimeInterval(
            start = command.startUtc,
            end = command.startUtc.plusSeconds(command.durationMinutes * 60L),
        )
        return scheduleBatch(
            studentId = command.studentId,
            requestedContractId = command.contractId,
            intervals = listOf(interval),
            actor = command.actor,
            sessionBuilder = { student, contract, now ->
                listOf(
                    LessonSessionFactory.createSingle(
                        studentId = student.id,
                        classGroupId = command.classGroupId,
                        contractId = contract?.id,
                        interval = interval,
                        channel = command.channel ?: student.preferredChannel,
                        meetingUrl = command.meetingUrl,
                        creditConsumed = contract?.hasCreditTracking() == true,
                        now = now,
                    ),
                ).asSuccess()
            },
        ).flatMap { it.first().asSuccess() }
    }

    fun scheduleRecurring(command: ScheduleRecurringLessonsCommand): DomainResult<List<LessonSession>> {
        val student = studentRepository.findById(command.studentId)
            ?: return DomainError.NotFound("Student", command.studentId.toString()).asFailure()
        val zoneResult = command.timezone
            ?.takeIf { it.isNotBlank() }
            ?.let(DateTimeConverter::parseZoneId)
            ?: student.timezone.asSuccess()

        return zoneResult.flatMap { zoneId ->
            val rule = RecurrenceRule(
                startDate = command.startDate,
                dayOfWeek = command.dayOfWeek,
                localTime = command.localTime,
                timezone = zoneId,
                durationMinutes = command.durationMinutes,
                occurrences = command.occurrences,
            )
            LessonSessionFactory.expandRecurring(
                studentId = student.id,
                classGroupId = command.classGroupId,
                contractId = command.contractId,
                channel = command.channel ?: student.preferredChannel,
                meetingUrl = command.meetingUrl,
                rule = rule,
                creditConsumed = false,
                now = clock.now(),
            ).flatMap { previewSessions ->
                scheduleBatch(
                    studentId = student.id,
                    requestedContractId = command.contractId,
                    intervals = previewSessions.map { it.interval },
                    actor = command.actor,
                    sessionBuilder = { resolvedStudent, contract, now ->
                        LessonSessionFactory.expandRecurring(
                            studentId = resolvedStudent.id,
                            classGroupId = command.classGroupId,
                            contractId = contract?.id,
                            channel = command.channel ?: resolvedStudent.preferredChannel,
                            meetingUrl = command.meetingUrl,
                            rule = rule,
                            creditConsumed = contract?.hasCreditTracking() == true,
                            now = now,
                        )
                    },
                )
            }
        }
    }

    private fun scheduleBatch(
        studentId: UUID,
        requestedContractId: UUID?,
        intervals: List<TimeInterval>,
        actor: String,
        sessionBuilder: (
            com.englishplatform.domain.student.Student,
            EnrollmentContract?,
            Instant,
        ) -> DomainResult<List<LessonSession>>,
    ): DomainResult<List<LessonSession>> = transactionRunner.inTransaction {
        val now = clock.now()
        val student = studentRepository.findById(studentId)
            ?: return@inTransaction DomainError.NotFound("Student", studentId.toString()).asFailure()
        val contract = resolveContract(studentId, requestedContractId, now)
        if (requestedContractId != null && contract == null) {
            return@inTransaction DomainError.NotFound("EnrollmentContract", requestedContractId.toString()).asFailure()
        }

        val validation = validationChain.validate(
            SchedulingValidationContext(
                student = student,
                contract = contract,
                intervals = intervals,
                now = now,
                requiredCredits = intervals.size,
            ),
        )
        if (validation is DomainResult.Failure) {
            return@inTransaction validation
        }

        val updatedContract = if (contract != null && contract.hasCreditTracking()) {
            when (val debitResult = contract.consumeCredits(intervals.size, now)) {
                is DomainResult.Failure -> return@inTransaction debitResult
                is DomainResult.Success -> contractRepository.save(debitResult.value)
            }
        } else {
            contract
        }

        sessionBuilder(student, updatedContract, now).flatMap { builtSessions ->
            val saved = lessonRepository.saveAll(builtSessions)
            if (updatedContract != null && updatedContract.hasCreditTracking()) {
                eventPublisher.publish(
                    CreditBalanceAdjustedEvent(
                        contractId = updatedContract.id,
                        studentId = student.id,
                        delta = -saved.size,
                        balanceAfter = updatedContract.remainingCredits,
                        reason = "LESSON_CONSUMED",
                        actor = actor,
                        occurredAt = now,
                    ),
                )
            }
            saved.forEach { lesson ->
                eventPublisher.publish(
                    LessonScheduledEvent(
                        lessonId = lesson.id,
                        studentId = lesson.studentId,
                        scheduledStart = lesson.interval.start,
                        scheduledEnd = lesson.interval.end,
                        channel = lesson.channel.name,
                        occurredAt = now,
                    ),
                )
            }
            saved.asSuccess()
        }
    }

    private fun resolveContract(
        studentId: UUID,
        requestedContractId: UUID?,
        now: Instant,
    ): EnrollmentContract? {
        if (requestedContractId != null) {
            val found = contractRepository.findById(requestedContractId)
            return found?.takeIf { it.studentId == studentId }
        }
        return contractRepository.findActiveByStudentId(studentId)
            .firstOrNull { it.isWithinValidity(now) }
    }
}
