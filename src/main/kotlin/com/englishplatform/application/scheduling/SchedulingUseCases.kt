package com.englishplatform.application.scheduling

import com.englishplatform.domain.scheduling.AttendanceStatus
import com.englishplatform.domain.scheduling.CancellationPolicy
import com.englishplatform.domain.scheduling.LessonRepository
import com.englishplatform.domain.scheduling.LessonSession
import com.englishplatform.domain.scheduling.LessonSessionFactory
import com.englishplatform.domain.scheduling.RecurrenceRule
import com.englishplatform.domain.scheduling.SchedulingValidationChain
import com.englishplatform.domain.scheduling.SchedulingValidationContext
import com.englishplatform.domain.shared.AttendanceRecordedEvent
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.CreditBalanceAdjustedEvent
import com.englishplatform.domain.shared.DateTimeConverter
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainEventPublisher
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.LessonCancelledEvent
import com.englishplatform.domain.shared.LessonRescheduledEvent
import com.englishplatform.domain.shared.LessonScheduledEvent
import com.englishplatform.domain.shared.TimeInterval
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.ContractCreationSpec
import com.englishplatform.domain.student.ContractFactory
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.domain.student.LessonChannel
import com.englishplatform.domain.student.StudentRepository
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.UUID

data class ScheduleSingleLessonCommand(
    val studentId: UUID,
    val contractId: UUID? = null,
    val classGroupId: UUID? = null,
    val startUtc: Instant,
    val durationMinutes: Long,
    val channel: LessonChannel? = null,
    val meetingUrl: String? = null,
    val actor: String = "teacher",
)

data class ScheduleRecurringLessonsCommand(
    val studentId: UUID,
    val contractId: UUID? = null,
    val classGroupId: UUID? = null,
    val startDate: LocalDate,
    val dayOfWeek: DayOfWeek,
    val localTime: LocalTime,
    val timezone: String? = null,
    val durationMinutes: Long,
    val occurrences: Int,
    val channel: LessonChannel? = null,
    val meetingUrl: String? = null,
    val actor: String = "teacher",
)

data class RescheduleLessonCommand(
    val lessonId: UUID,
    val newStartUtc: Instant,
    val newDurationMinutes: Long? = null,
    val reason: String = "",
    val forceOutOfPolicyOverride: Boolean = false,
    val actor: String = "teacher",
)

data class CancelLessonCommand(
    val lessonId: UUID,
    val reason: String = "",
    val forceOutOfPolicyOverride: Boolean = false,
    val actor: String = "teacher",
)

data class RecordAttendanceCommand(
    val lessonId: UUID,
    val attendanceStatus: AttendanceStatus,
    val postLessonSummary: String? = null,
)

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

class RescheduleLessonUseCase(
    private val studentRepository: StudentRepository,
    private val lessonRepository: LessonRepository,
    private val validationChain: SchedulingValidationChain,
    private val cancellationPolicy: CancellationPolicy,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
    private val eventPublisher: DomainEventPublisher,
) {
    fun execute(command: RescheduleLessonCommand): DomainResult<LessonSession> =
        transactionRunner.inTransaction {
            val now = clock.now()
            val original = lessonRepository.findById(command.lessonId)
                ?: return@inTransaction DomainError.NotFound("LessonSession", command.lessonId.toString()).asFailure()
            val student = studentRepository.findById(original.studentId)
                ?: return@inTransaction DomainError.NotFound("Student", original.studentId.toString()).asFailure()

            val withinPolicy = cancellationPolicy.isWithinNoticeWindow(original.interval.start, now)
            if (!withinPolicy && !command.forceOutOfPolicyOverride) {
                return@inTransaction DomainError.RuleViolation(
                    rule = "OUT_OF_POLICY_RESCHEDULE",
                    message = "Rescheduling violates the advance notice policy; provide forceOutOfPolicyOverride with a reason",
                ).asFailure()
            }
            if (!withinPolicy && command.reason.isBlank()) {
                return@inTransaction DomainError.ValidationError(
                    field = "reason",
                    message = "A reason is mandatory when overriding the reschedule notice policy",
                ).asFailure()
            }

            val duration = command.newDurationMinutes ?: original.interval.durationMinutes()
            if (duration <= 0L) {
                return@inTransaction DomainError.ValidationError("newDurationMinutes", "Duration must be positive").asFailure()
            }
            val newInterval = TimeInterval(
                start = command.newStartUtc,
                end = command.newStartUtc.plusSeconds(duration * 60L),
            )

            val validation = validationChain.validate(
                SchedulingValidationContext(
                    student = student,
                    contract = null,
                    intervals = listOf(newInterval),
                    now = now,
                    requiredCredits = 0,
                    excludeLessonId = original.id,
                    allowAdvanceOverride = command.forceOutOfPolicyOverride,
                ),
            )
            if (validation is DomainResult.Failure) {
                return@inTransaction validation
            }

            original.markRescheduled(now).flatMap { markedOriginal ->
                lessonRepository.save(markedOriginal)
                val replacement = LessonSessionFactory.createSingle(
                    studentId = original.studentId,
                    classGroupId = original.classGroupId,
                    contractId = original.contractId,
                    interval = newInterval,
                    channel = original.channel,
                    meetingUrl = original.meetingUrl,
                    creditConsumed = original.creditConsumed,
                    now = now,
                    recurrenceSeriesId = original.recurrenceSeriesId,
                )
                val savedReplacement = lessonRepository.save(replacement)
                eventPublisher.publish(
                    LessonRescheduledEvent(
                        lessonId = savedReplacement.id,
                        studentId = savedReplacement.studentId,
                        previousStart = original.interval.start,
                        newStart = savedReplacement.interval.start,
                        outOfPolicy = !withinPolicy,
                        reason = command.reason.ifBlank { "Rescheduled within policy" },
                        actor = command.actor,
                        occurredAt = now,
                    ),
                )
                savedReplacement.asSuccess()
            }
        }
}

class CancelLessonUseCase(
    private val lessonRepository: LessonRepository,
    private val contractRepository: ContractRepository,
    private val cancellationPolicy: CancellationPolicy,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
    private val eventPublisher: DomainEventPublisher,
) {
    fun execute(command: CancelLessonCommand): DomainResult<LessonSession> =
        transactionRunner.inTransaction {
            val now = clock.now()
            val lesson = lessonRepository.findById(command.lessonId)
                ?: return@inTransaction DomainError.NotFound("LessonSession", command.lessonId.toString()).asFailure()
            val decision = cancellationPolicy.evaluate(
                lesson = lesson,
                cancelledAt = now,
                forceOverride = command.forceOutOfPolicyOverride,
            )
            if (decision.outOfPolicyOverride && command.reason.isBlank()) {
                return@inTransaction DomainError.ValidationError(
                    field = "reason",
                    message = "A reason is mandatory for out-of-policy cancellation override",
                ).asFailure()
            }

            lesson.markCancelled(decision.resultingStatus, now).flatMap { cancelled ->
                val saved = lessonRepository.save(cancelled)
                if (decision.refundCredit && lesson.contractId != null) {
                    val contract = contractRepository.findById(lesson.contractId)
                    if (contract != null && contract.hasCreditTracking()) {
                        contract.adjustCredits(+1, now).getOrNull()?.let { refunded ->
                            val savedContract = contractRepository.save(refunded)
                            eventPublisher.publish(
                                CreditBalanceAdjustedEvent(
                                    contractId = savedContract.id,
                                    studentId = savedContract.studentId,
                                    delta = +1,
                                    balanceAfter = savedContract.remainingCredits,
                                    reason = "CANCEL_REFUND",
                                    actor = command.actor,
                                    occurredAt = now,
                                ),
                            )
                        }
                    }
                }
                if (decision.grantMakeupCredit) {
                    val makeupSpec = ContractCreationSpec.MakeupCredit(
                        studentId = lesson.studentId,
                        credits = 1,
                        validFrom = now,
                        validUntil = now.plus(decision.makeupExpiryDays, ChronoUnit.DAYS),
                    )
                    ContractFactory.create(makeupSpec, now).getOrNull()?.let { makeup ->
                        val savedMakeup = contractRepository.save(makeup)
                        eventPublisher.publish(
                            CreditBalanceAdjustedEvent(
                                contractId = savedMakeup.id,
                                studentId = savedMakeup.studentId,
                                delta = +1,
                                balanceAfter = savedMakeup.remainingCredits,
                                reason = "MAKEUP_GRANT",
                                actor = command.actor,
                                occurredAt = now,
                            ),
                        )
                    }
                }
                eventPublisher.publish(
                    LessonCancelledEvent(
                        lessonId = saved.id,
                        studentId = saved.studentId,
                        lateCancellation = decision.lateCancellation,
                        outOfPolicyOverride = decision.outOfPolicyOverride,
                        creditRefunded = decision.refundCredit,
                        makeupCreditGranted = decision.grantMakeupCredit,
                        reason = command.reason.ifBlank { "Cancelled" },
                        actor = command.actor,
                        occurredAt = now,
                    ),
                )
                saved.asSuccess()
            }
        }
}

class RecordAttendanceUseCase(
    private val lessonRepository: LessonRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
    private val eventPublisher: DomainEventPublisher,
) {
    fun execute(command: RecordAttendanceCommand): DomainResult<LessonSession> =
        transactionRunner.inTransaction {
            val now = clock.now()
            val lesson = lessonRepository.findById(command.lessonId)
                ?: return@inTransaction DomainError.NotFound("LessonSession", command.lessonId.toString()).asFailure()
            lesson.recordAttendance(command.attendanceStatus, command.postLessonSummary, now).flatMap { updated ->
                val saved = lessonRepository.save(updated)
                eventPublisher.publish(
                    AttendanceRecordedEvent(
                        lessonId = saved.id,
                        studentId = saved.studentId,
                        attendanceStatus = saved.attendanceStatus.name,
                        summary = saved.postLessonSummary,
                        occurredAt = now,
                    ),
                )
                saved.asSuccess()
            }
        }
}

class QueryLessonsUseCase(
    private val lessonRepository: LessonRepository,
) {
    fun byStudent(studentId: UUID): List<LessonSession> = lessonRepository.findByStudentId(studentId)
    fun agenda(from: Instant, to: Instant): List<LessonSession> = lessonRepository.findBetween(from, to)
}
