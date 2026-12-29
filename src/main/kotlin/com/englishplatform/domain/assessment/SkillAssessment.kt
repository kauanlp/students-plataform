package com.englishplatform.domain.assessment

import com.englishplatform.domain.student.CefrLevel
import java.time.Instant
import java.util.UUID

data class SkillAssessment(
    val id: UUID,
    val studentId: UUID,
    val lessonSessionId: UUID?,
    val skill: LanguageSkill,
    val score: SkillScore,
    val targetCefrLevel: CefrLevel,
    val rubricNotes: String,
    val assessedAt: Instant,
)
