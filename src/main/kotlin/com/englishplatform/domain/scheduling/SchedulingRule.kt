package com.englishplatform.domain.scheduling

import com.englishplatform.domain.shared.DomainResult

interface SchedulingRule {
    fun validate(context: SchedulingValidationContext): DomainResult<Unit>
}
