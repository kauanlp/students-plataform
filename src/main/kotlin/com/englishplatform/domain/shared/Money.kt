package com.englishplatform.domain.shared

import java.math.BigDecimal
import java.math.RoundingMode

data class Money(
    val amountMinorUnits: Long,
    val currency: String = DEFAULT_CURRENCY,
) {
    init {
        require(currency.matches(CURRENCY_REGEX)) {
            "Currency must be a 3-letter ISO-4217 uppercase code, got: $currency"
        }
    }

    fun isPositive(): Boolean = amountMinorUnits > 0L
    fun isNonNegative(): Boolean = amountMinorUnits >= 0L

    operator fun plus(other: Money): Money {
        requireSameCurrency(other)
        return copy(amountMinorUnits = amountMinorUnits + other.amountMinorUnits)
    }

    operator fun minus(other: Money): Money {
        requireSameCurrency(other)
        return copy(amountMinorUnits = amountMinorUnits - other.amountMinorUnits)
    }

    operator fun times(multiplier: Int): Money =
        copy(amountMinorUnits = amountMinorUnits * multiplier)

    fun toMajorUnits(): BigDecimal =
        BigDecimal.valueOf(amountMinorUnits, 2).setScale(2, RoundingMode.HALF_UP)

    private fun requireSameCurrency(other: Money) {
        require(currency == other.currency) {
            "Currency mismatch: $currency vs ${other.currency}"
        }
    }

    companion object {
        const val DEFAULT_CURRENCY = "BRL"
        private val CURRENCY_REGEX = Regex("^[A-Z]{3}$")

        fun zero(currency: String = DEFAULT_CURRENCY): Money = Money(0L, currency)

        fun fromMajorUnits(amount: BigDecimal, currency: String = DEFAULT_CURRENCY): Money =
            Money(
                amountMinorUnits = amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact(),
                currency = currency.uppercase(),
            )
    }
}
