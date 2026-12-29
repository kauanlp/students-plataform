package com.englishplatform.domain.billing

import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.student.ContractType
import com.englishplatform.domain.student.EnrollmentContract
import java.time.YearMonth

class MonthlyFixedBillingStrategy : BillingCalculationStrategy {
    override fun supports(contractType: ContractType): Boolean =
        contractType == ContractType.MONTHLY_FIXED

    override fun calculate(contract: EnrollmentContract, referenceMonth: YearMonth): DomainResult<BillingCharge> {
        val day = contract.billingDayOfMonth ?: 5
        val clampedDay = minOf(day, referenceMonth.lengthOfMonth())
        return BillingCharge(
            amount = contract.price,
            description = "Monthly tuition - $referenceMonth",
            dueDate = referenceMonth.atDay(clampedDay),
        ).asSuccess()
    }
}
