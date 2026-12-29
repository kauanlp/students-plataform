package com.englishplatform.adapters.web.curriculum

import jakarta.validation.constraints.NotBlank

data class SubmitHomeworkRequest(
    @field:NotBlank val submissionNotes: String,
)
