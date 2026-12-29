package com.englishplatform.domain.scheduling

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import java.time.Duration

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
