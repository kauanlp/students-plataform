package com.englishplatform.domain.student

import com.englishplatform.domain.shared.Money
import java.time.Instant
import java.util.UUID

sealed interface ContractCreationSpec {
    val studentId: UUID
    val validFrom: Instant

    data class MonthlyFixed(
        override val studentId: UUID,
        val monthlyFee: Money,
        val billingDayOfMonth: Int,
        override val validFrom: Instant,
        val validUntil: Instant? = null,
    ) : ContractCreationSpec

    data class CreditPackage(
        override val studentId: UUID,
        val totalCredits: Int,
        val packagePrice: Money,
        override val validFrom: Instant,
        val validUntil: Instant? = null,
    ) : ContractCreationSpec

    data class MakeupCredit(
        override val studentId: UUID,
        val credits: Int,
        override val validFrom: Instant,
        val validUntil: Instant,
        val currency: String = Money.DEFAULT_CURRENCY,
    ) : ContractCreationSpec
}
