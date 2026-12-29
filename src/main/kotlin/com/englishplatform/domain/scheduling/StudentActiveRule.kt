package com.englishplatform.domain.scheduling

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.student.Student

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
