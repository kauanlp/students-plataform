package com.englishplatform.domain.shared

import java.time.Instant
import java.util.UUID

data class AttendanceRecordedEvent(
    val lessonId: UUID,
    val studentId: UUID,
    val attendanceStatus: String,
    val summary: String?,
    override val occurredAt: Instant,
) : DomainEvent
