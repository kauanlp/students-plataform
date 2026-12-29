package com.englishplatform.domain.curriculum

import com.englishplatform.domain.student.CefrLevel
import java.time.Instant
import java.util.UUID

data class StudyTrack(
    val id: UUID,
    val title: String,
    val cefrLevel: CefrLevel,
    val description: String,
    val topics: List<String>,
    val createdAt: Instant,
)
