package com.englishplatform.domain.billing

import com.englishplatform.domain.shared.Money
import java.time.LocalDate

data class BillingCharge(
    val amount: Money,
    val description: String,
    val dueDate: LocalDate,
)
