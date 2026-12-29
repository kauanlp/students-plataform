package com.englishplatform.adapters.web.scheduling

import com.englishplatform.domain.scheduling.AttendanceStatus
import com.englishplatform.domain.scheduling.LessonSession
import com.englishplatform.domain.scheduling.LessonStatus
import com.englishplatform.domain.shared.DateTimeConverter
import com.englishplatform.domain.student.LessonChannel
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

data class ScheduleSingleLessonRequest(
    @field:NotNull val studentId: UUID,
    val contractId: UUID? = null,
    val classGroupId: UUID? = null,
    @field:NotNull val startUtc: Instant,
    @field:Min(30) @field:Max(180) val durationMinutes: Long = 60L,
    val channel: LessonChannel? = null,
    val meetingUrl: String? = null,
)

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

data class RescheduleLessonRequest(
    @field:NotNull val newStartUtc: Instant,
    val newDurationMinutes: Long? = null,
    val reason: String = "",
    val forceOutOfPolicyOverride: Boolean = false,
)

data class CancelLessonRequest(
    val reason: String = "",
    val forceOutOfPolicyOverride: Boolean = false,
)

data class RecordAttendanceRequest(
    @field:NotNull val attendanceStatus: AttendanceStatus,
    val postLessonSummary: String? = null,
)

data class LessonResponse(
    val id: UUID,
    val studentId: UUID,
    val classGroupId: UUID?,
    val contractId: UUID?,
    val scheduledStartUtc: Instant,
    val scheduledEndUtc: Instant,
    val scheduledStartLocal: String,
    val scheduledEndLocal: String,
    val displayTimezone: String,
    val channel: LessonChannel,
    val meetingUrl: String?,
    val status: LessonStatus,
    val attendanceStatus: AttendanceStatus,
    val postLessonSummary: String?,
    val recurrenceSeriesId: UUID?,
    val creditConsumed: Boolean,
)

object SchedulingWebMapper {
    fun toResponse(lesson: LessonSession, displayZone: ZoneId): LessonResponse = LessonResponse(
        id = lesson.id,
        studentId = lesson.studentId,
        classGroupId = lesson.classGroupId,
        contractId = lesson.contractId,
        scheduledStartUtc = lesson.interval.start,
        scheduledEndUtc = lesson.interval.end,
        scheduledStartLocal = DateTimeConverter.formatInZone(lesson.interval.start, displayZone),
        scheduledEndLocal = DateTimeConverter.formatInZone(lesson.interval.end, displayZone),
        displayTimezone = displayZone.id,
        channel = lesson.channel,
        meetingUrl = lesson.meetingUrl,
        status = lesson.status,
        attendanceStatus = lesson.attendanceStatus,
        postLessonSummary = lesson.postLessonSummary,
        recurrenceSeriesId = lesson.recurrenceSeriesId,
        creditConsumed = lesson.creditConsumed,
    )
}
