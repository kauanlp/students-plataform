package com.englishplatform.domain.scheduling

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess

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
