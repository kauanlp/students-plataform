package com.englishplatform.domain.shared

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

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
