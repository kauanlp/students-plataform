package com.englishplatform.adapters.web.billing

import jakarta.validation.constraints.NotBlank

data class ReasonRequest(
    @field:NotBlank val reason: String,
)
