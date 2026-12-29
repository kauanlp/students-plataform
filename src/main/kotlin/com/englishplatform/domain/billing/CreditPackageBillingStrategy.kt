package com.englishplatform.domain.billing

import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.student.ContractType
import com.englishplatform.domain.student.EnrollmentContract
import java.time.YearMonth

class CreditPackageBillingStrategy : BillingCalculationStrategy {
    override fun supports(contractType: ContractType): Boolean =
        contractType == ContractType.CREDIT_PACKAGE

    override fun calculate(contract: EnrollmentContract, referenceMonth: YearMonth): DomainResult<BillingCharge> =
        BillingCharge(
            amount = contract.price,
            description = "Lesson package (${contract.totalCredits} credits)",
            dueDate = referenceMonth.atDay(minOf(10, referenceMonth.lengthOfMonth())),
        ).asSuccess()
}
