package com.englishplatform.adapters.web.student

import com.englishplatform.domain.shared.Money
import com.englishplatform.domain.student.ContractType
import jakarta.validation.constraints.NotNull
import java.math.BigDecimal
import java.time.Instant

data class CreateContractRequest(
    @field:NotNull val type: ContractType,
    val totalCredits: Int? = null,
    val priceAmount: BigDecimal? = null,
    val currency: String = Money.DEFAULT_CURRENCY,
    val billingDayOfMonth: Int? = null,
    val validFrom: Instant? = null,
    val validUntil: Instant? = null,
)
