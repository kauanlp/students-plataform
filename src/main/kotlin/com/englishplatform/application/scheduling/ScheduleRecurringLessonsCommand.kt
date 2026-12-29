package com.englishplatform.application.scheduling

import com.englishplatform.domain.student.LessonChannel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class ScheduleRecurringLessonsCommand(
    val studentId: UUID,
    val contractId: UUID? = null,
    val classGroupId: UUID? = null,
    val startDate: LocalDate,
    val dayOfWeek: DayOfWeek,
    val localTime: LocalTime,
    val timezone: String? = null,
    val durationMinutes: Long,
    val occurrences: Int,
    val channel: LessonChannel? = null,
    val meetingUrl: String? = null,
    val actor: String = "teacher",
)
