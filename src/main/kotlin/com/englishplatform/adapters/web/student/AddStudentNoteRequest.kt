package com.englishplatform.adapters.web.student

import jakarta.validation.constraints.NotBlank

data class AddStudentNoteRequest(
    @field:NotBlank val content: String,
    val author: String = "teacher",
)
