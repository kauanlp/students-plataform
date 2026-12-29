package com.englishplatform.adapters.web.scheduling

import com.englishplatform.domain.student.LessonChannel
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class ScheduleRecurringLessonsRequest(
    @field:NotNull val studentId: UUID,
    val contractId: UUID? = null,
    val classGroupId: UUID? = null,
    @field:NotNull val startDate: LocalDate,
    @field:NotNull val dayOfWeek: DayOfWeek,
    @field:NotNull val localTime: LocalTime,
    val timezone: String? = null,
    @field:Min(30) @field:Max(180) val durationMinutes: Long = 60L,
    @field:Min(1) @field:Max(52) val occurrences: Int,
    val channel: LessonChannel? = null,
    val meetingUrl: String? = null,
)
