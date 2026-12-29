package com.englishplatform.domain.scheduling

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TimeInterval
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.domain.student.Student
import java.time.Duration
import java.time.Instant
import java.util.UUID

data class SchedulingValidationContext(
    val student: Student,
    val contract: EnrollmentContract?,
    val intervals: List<TimeInterval>,
    val now: Instant,
    val requiredCredits: Int = intervals.size,
    val excludeLessonId: UUID? = null,
    val allowAdvanceOverride: Boolean = false,
)

interface SchedulingRule {
    fun validate(context: SchedulingValidationContext): DomainResult<Unit>
}

class StudentActiveRule : SchedulingRule {
    override fun validate(context: SchedulingValidationContext): DomainResult<Unit> =
        if (context.student.isActive()) {
            Unit.asSuccess()
        } else {
            DomainError.RuleViolation(
                rule = "STUDENT_BLOCKED",
                message = "Student ${context.student.id} has status ${context.student.status} and cannot schedule lessons",
            ).asFailure()
        }
}

class DurationBoundsRule(
    private val minMinutes: Long = 30L,
    private val maxMinutes: Long = 180L,
) : SchedulingRule {
    override fun validate(context: SchedulingValidationContext): DomainResult<Unit> {
        for (interval in context.intervals) {
            val minutes = interval.durationMinutes()
            if (minutes !in minMinutes..maxMinutes) {
                return DomainError.ValidationError(
                    field = "durationMinutes",
                    message = "Lesson duration must be between $minMinutes and $maxMinutes minutes, got $minutes",
                ).asFailure()
            }
        }
        return Unit.asSuccess()
    }
}

class MinimumAdvanceNoticeRule(
    private val minimumAdvanceHours: Long,
) : SchedulingRule {
    override fun validate(context: SchedulingValidationContext): DomainResult<Unit> {
        if (context.allowAdvanceOverride) return Unit.asSuccess()
        val earliestAllowed = context.now.plus(Duration.ofHours(minimumAdvanceHours))
        for (interval in context.intervals) {
            if (interval.start.isBefore(earliestAllowed)) {
                return DomainError.RuleViolation(
                    rule = "MINIMUM_ADVANCE_NOTICE",
                    message = "Lesson must be scheduled at least $minimumAdvanceHours hours in advance",
                ).asFailure()
            }
        }
        return Unit.asSuccess()
    }
}

class TeacherAvailabilityRule(
    private val lessonRepository: LessonRepository,
) : SchedulingRule {
    override fun validate(context: SchedulingValidationContext): DomainResult<Unit> {
        for (i in context.intervals.indices) {
            val current = context.intervals[i]
            for (j in i + 1 until context.intervals.size) {
                if (current.overlaps(context.intervals[j])) {
                    return DomainError.Conflict(
                        message = "Requested slots overlap with each other: ${current.start}..${current.end}",
                        code = "TIME_SLOT_CONFLICT",
                    ).asFailure()
                }
            }
            val conflicts = lessonRepository.findConflictingActiveLessons(
                interval = current,
                excludeLessonId = context.excludeLessonId,
            )
            if (conflicts.isNotEmpty()) {
                return DomainError.Conflict(
                    message = "Time slot ${current.start}..${current.end} conflicts with existing lesson ${conflicts.first().id}",
                    code = "TIME_SLOT_CONFLICT",
                ).asFailure()
            }
        }
        return Unit.asSuccess()
    }
}

class ContractBalanceRule : SchedulingRule {
    override fun validate(context: SchedulingValidationContext): DomainResult<Unit> {
        if (context.requiredCredits <= 0) return Unit.asSuccess()
        val contract = context.contract ?: return DomainError.RuleViolation(
            rule = "ACTIVE_CONTRACT_REQUIRED",
            message = "An active contract is required to schedule lessons",
        ).asFailure()

        val lastLessonStart = context.intervals.maxOf { it.start }
        if (!contract.isWithinValidity(context.now) || !contract.isWithinValidity(lastLessonStart)) {
            return DomainError.RuleViolation(
                rule = "CONTRACT_VALIDITY_EXCEEDED",
                message = "Contract ${contract.id} does not cover the requested lesson dates",
            ).asFailure()
        }
        if (contract.hasCreditTracking() && contract.remainingCredits < context.requiredCredits) {
            return DomainError.InsufficientCredits(
                studentId = context.student.id.toString(),
                required = context.requiredCredits,
                available = contract.remainingCredits,
            ).asFailure()
        }
        return Unit.asSuccess()
    }
}

class SchedulingValidationChain(
    private val rules: List<SchedulingRule>,
) {
    fun validate(context: SchedulingValidationContext): DomainResult<Unit> {
        for (rule in rules) {
            val result = rule.validate(context)
            if (result.isFailure) return result
        }
        return Unit.asSuccess()
    }
}
