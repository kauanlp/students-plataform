package com.englishplatform.infrastructure.persistence.mapper

import com.englishplatform.domain.scheduling.LessonSession
import com.englishplatform.domain.shared.TimeInterval
import com.englishplatform.infrastructure.persistence.entity.LessonSessionEntity

object SchedulingPersistenceMapper {
    fun toDomain(entity: LessonSessionEntity): LessonSession = LessonSession(
        id = entity.id,
        studentId = entity.studentId,
        classGroupId = entity.classGroupId,
        contractId = entity.contractId,
        interval = TimeInterval(entity.scheduledStart, entity.scheduledEnd),
        channel = entity.channel,
        meetingUrl = entity.meetingUrl,
        status = entity.status,
        attendanceStatus = entity.attendanceStatus,
        postLessonSummary = entity.postLessonSummary,
        recurrenceSeriesId = entity.recurrenceSeriesId,
        creditConsumed = entity.creditConsumed,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
    )

    fun toEntity(domain: LessonSession): LessonSessionEntity = LessonSessionEntity(
        id = domain.id,
        studentId = domain.studentId,
        classGroupId = domain.classGroupId,
        contractId = domain.contractId,
        scheduledStart = domain.interval.start,
        scheduledEnd = domain.interval.end,
        channel = domain.channel,
        meetingUrl = domain.meetingUrl,
        status = domain.status,
        attendanceStatus = domain.attendanceStatus,
        postLessonSummary = domain.postLessonSummary,
        recurrenceSeriesId = domain.recurrenceSeriesId,
        creditConsumed = domain.creditConsumed,
        createdAt = domain.createdAt,
        updatedAt = domain.updatedAt,
    )
}
