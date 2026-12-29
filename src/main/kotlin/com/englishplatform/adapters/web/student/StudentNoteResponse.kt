package com.englishplatform.adapters.web.student

import java.time.Instant
import java.util.UUID

data class StudentNoteResponse(
    val id: UUID,
    val studentId: UUID,
    val author: String,
    val content: String,
    val createdAt: Instant,
)
