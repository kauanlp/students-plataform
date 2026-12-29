package com.englishplatform.adapters.web.scheduling

import com.englishplatform.domain.scheduling.LessonSession
import com.englishplatform.domain.shared.DateTimeConverter
import java.time.ZoneId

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
