package com.englishplatform.domain.student

import java.time.Instant
import java.util.UUID

data class StudentNote(
    val id: UUID,
    val studentId: UUID,
    val author: String,
    val content: String,
    val createdAt: Instant,
)
