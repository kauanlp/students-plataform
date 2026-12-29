package com.englishplatform.domain.scheduling

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class RecurrenceRule(
    val startDate: LocalDate,
    val dayOfWeek: DayOfWeek,
    val localTime: LocalTime,
    val timezone: ZoneId,
    val durationMinutes: Long,
    val occurrences: Int,
)
