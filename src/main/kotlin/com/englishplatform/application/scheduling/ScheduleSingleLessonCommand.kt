package com.englishplatform.application.scheduling

import com.englishplatform.domain.student.LessonChannel
import java.time.Instant
import java.util.UUID

data class ScheduleSingleLessonCommand(
    val studentId: UUID,
    val contractId: UUID? = null,
    val classGroupId: UUID? = null,
    val startUtc: Instant,
    val durationMinutes: Long,
    val channel: LessonChannel? = null,
    val meetingUrl: String? = null,
    val actor: String = "teacher",
)
