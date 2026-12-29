package com.englishplatform.domain.scheduling

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess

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
