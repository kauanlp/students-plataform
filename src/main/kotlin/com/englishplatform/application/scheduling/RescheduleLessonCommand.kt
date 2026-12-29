package com.englishplatform.application.scheduling

import java.time.Instant
import java.util.UUID

data class RescheduleLessonCommand(
    val lessonId: UUID,
    val newStartUtc: Instant,
    val newDurationMinutes: Long? = null,
    val reason: String = "",
    val forceOutOfPolicyOverride: Boolean = false,
    val actor: String = "teacher",
)
