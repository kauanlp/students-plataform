package com.englishplatform.domain.shared

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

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

data class TimeInterval(
    val start: Instant,
    val end: Instant,
) {
    init {
        require(end.isAfter(start)) {
            "Interval end ($end) must be strictly after start ($start)"
        }
    }

    fun durationMinutes(): Long = Duration.between(start, end).toMinutes()

    fun overlaps(other: TimeInterval): Boolean =
        start.isBefore(other.end) && other.start.isBefore(end)
}

object DateTimeConverter {
    private val ISO_OFFSET_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME

    fun parseZoneId(zoneId: String): DomainResult<ZoneId> =
        runCatching { ZoneId.of(zoneId.trim()) }
            .fold(
                onSuccess = { it.asSuccess() },
                onFailure = {
                    DomainError.ValidationError("timezone", "Invalid IANA timezone: '$zoneId'").asFailure()
                },
            )

    fun toZoned(instant: Instant, zoneId: ZoneId): ZonedDateTime =
        instant.atZone(zoneId)

    fun formatInZone(instant: Instant, zoneId: ZoneId): String =
        ISO_OFFSET_FORMATTER.format(toZoned(instant, zoneId))

    fun localToUtcInstant(date: LocalDate, localTime: LocalTime, zoneId: ZoneId): Instant =
        ZonedDateTime.of(date, localTime, zoneId).toInstant()

    fun utcDate(instant: Instant): LocalDate =
        instant.atZone(ZoneOffset.UTC).toLocalDate()
}
