package com.englishplatform.adapters.web.scheduling

import com.englishplatform.domain.scheduling.AttendanceStatus
import com.englishplatform.domain.scheduling.LessonStatus
import com.englishplatform.domain.student.LessonChannel
import java.time.Instant
import java.util.UUID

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
