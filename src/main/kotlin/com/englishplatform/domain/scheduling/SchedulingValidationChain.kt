package com.englishplatform.domain.scheduling

import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asSuccess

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
