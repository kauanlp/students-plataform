package com.englishplatform.adapters.web.scheduling

import jakarta.validation.constraints.NotNull
import java.time.Instant

data class RescheduleLessonRequest(
    @field:NotNull val newStartUtc: Instant,
    val newDurationMinutes: Long? = null,
    val reason: String = "",
    val forceOutOfPolicyOverride: Boolean = false,
)
