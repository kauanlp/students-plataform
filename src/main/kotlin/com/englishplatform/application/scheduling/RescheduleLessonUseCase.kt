package com.englishplatform.application.scheduling

import com.englishplatform.domain.scheduling.CancellationPolicy
import com.englishplatform.domain.scheduling.LessonRepository
import com.englishplatform.domain.scheduling.LessonSession
import com.englishplatform.domain.scheduling.LessonSessionFactory
import com.englishplatform.domain.scheduling.SchedulingValidationChain
import com.englishplatform.domain.scheduling.SchedulingValidationContext
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainEventPublisher
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.LessonRescheduledEvent
import com.englishplatform.domain.shared.TimeInterval
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.StudentRepository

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
