package com.englishplatform.domain.shared

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ValueObjectsTest {

    @Test
    fun `money performs safe minor-unit arithmetic and rejects currency mismatch`() {
        val monthly = Money.fromMajorUnits(BigDecimal("450.00"), "BRL")
        val discount = Money.fromMajorUnits(BigDecimal("50.00"), "BRL")

        assertEquals(45000L, monthly.amountMinorUnits)
        assertEquals(BigDecimal("400.00"), (monthly - discount).toMajorUnits())
        assertEquals(BigDecimal("900.00"), (monthly * 2).toMajorUnits())

        assertThrows(IllegalArgumentException::class.java) {
            monthly + Money(1000L, "USD")
        }
    }

    @Test
    fun `time interval detects overlaps accurately and allows adjacent slots`() {
        val first = TimeInterval(
            start = Instant.parse("2026-05-10T14:00:00Z"),
            end = Instant.parse("2026-05-10T15:00:00Z"),
        )
        val overlapping = TimeInterval(
            start = Instant.parse("2026-05-10T14:30:00Z"),
            end = Instant.parse("2026-05-10T15:30:00Z"),
        )
        val adjacent = TimeInterval(
            start = Instant.parse("2026-05-10T15:00:00Z"),
            end = Instant.parse("2026-05-10T16:00:00Z"),
        )

        assertTrue(first.overlaps(overlapping))
        assertTrue(overlapping.overlaps(first))
        assertFalse(first.overlaps(adjacent))
        assertEquals(60L, first.durationMinutes())
    }

    @Test
    fun `date time converter converts local timezone to UTC and validates IANA zone`() {
        val saoPaulo = DateTimeConverter.parseZoneId("America/Sao_Paulo").getOrNull()!!
        val instant = DateTimeConverter.localToUtcInstant(
            date = LocalDate.of(2026, 6, 15),
            localTime = LocalTime.of(10, 0),
            zoneId = saoPaulo,
        )

        assertEquals(Instant.parse("2026-06-15T13:00:00Z"), instant)
        assertEquals("2026-06-15T10:00:00-03:00", DateTimeConverter.formatInZone(instant, ZoneId.of("America/Sao_Paulo")))
        assertTrue(DateTimeConverter.parseZoneId("Mars/Olympus").isFailure)
    }
}
