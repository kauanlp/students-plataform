package com.englishplatform.adapters.web.curriculum

import com.englishplatform.domain.student.CefrLevel
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull

data class CreateStudyTrackRequest(
    @field:NotBlank val title: String,
    @field:NotNull val cefrLevel: CefrLevel,
    val description: String = "",
    @field:NotEmpty val topics: List<String>,
)
