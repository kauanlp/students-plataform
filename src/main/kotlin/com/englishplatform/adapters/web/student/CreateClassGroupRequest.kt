package com.englishplatform.adapters.web.student

import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.LessonChannel
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import java.util.UUID

data class CreateClassGroupRequest(
    @field:NotBlank val name: String,
    @field:NotNull val cefrLevel: CefrLevel,
    @field:NotNull val channel: LessonChannel,
    @field:Min(2) @field:Max(10) val maxStudents: Int = 4,
    val initialStudentIds: Set<UUID> = emptySet(),
)
