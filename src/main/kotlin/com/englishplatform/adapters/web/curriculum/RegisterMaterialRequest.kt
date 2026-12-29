package com.englishplatform.adapters.web.curriculum

import com.englishplatform.domain.curriculum.MaterialType
import com.englishplatform.domain.student.CefrLevel
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull

data class RegisterMaterialRequest(
    @field:NotBlank val title: String,
    @field:NotNull val type: MaterialType,
    @field:NotBlank val resourceUrl: String,
    @field:NotNull val cefrLevel: CefrLevel,
    val tags: Set<String> = emptySet(),
    val description: String? = null,
)
