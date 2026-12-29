package com.englishplatform.adapters.web.curriculum

import jakarta.validation.constraints.NotBlank

data class ReviewHomeworkRequest(
    @field:NotBlank val teacherFeedback: String,
)
