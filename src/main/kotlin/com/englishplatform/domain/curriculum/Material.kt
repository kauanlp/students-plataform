package com.englishplatform.domain.curriculum

import com.englishplatform.domain.student.CefrLevel
import java.time.Instant
import java.util.UUID

data class Material(
    val id: UUID,
    val title: String,
    val type: MaterialType,
    val resourceUrl: String,
    val cefrLevel: CefrLevel,
    val tags: Set<String>,
    val description: String?,
    val createdAt: Instant,
)
