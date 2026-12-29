package com.englishplatform.adapters.web.curriculum

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import java.time.Instant
import java.util.UUID

data class AssignHomeworkRequest(
    @field:NotNull val studentId: UUID,
    val lessonSessionId: UUID? = null,
    val materialId: UUID? = null,
    @field:NotBlank val title: String,
    val instructions: String = "",
    val dueAt: Instant? = null,
)
