package com.englishplatform.adapters.web.billing

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull

data class AdjustCreditsRequest(
    @field:NotNull val delta: Int,
    @field:NotBlank val reason: String,
)
