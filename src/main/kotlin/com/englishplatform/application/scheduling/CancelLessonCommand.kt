package com.englishplatform.application.scheduling

import java.util.UUID

data class CancelLessonCommand(
    val lessonId: UUID,
    val reason: String = "",
    val forceOutOfPolicyOverride: Boolean = false,
    val actor: String = "teacher",
)
