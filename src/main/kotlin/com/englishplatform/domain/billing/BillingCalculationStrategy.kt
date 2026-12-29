package com.englishplatform.domain.billing

import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.student.ContractType
import com.englishplatform.domain.student.EnrollmentContract
import java.time.YearMonth

interface BillingCalculationStrategy {
    fun supports(contractType: ContractType): Boolean
    fun calculate(contract: EnrollmentContract, referenceMonth: YearMonth): DomainResult<BillingCharge>
}
