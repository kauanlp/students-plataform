package com.englishplatform.adapters.web.assessment

import com.englishplatform.domain.assessment.LanguageSkill
import com.englishplatform.domain.student.CefrLevel
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class SkillAssessmentResponse(
    val id: UUID,
    val studentId: UUID,
    val lessonSessionId: UUID?,
    val skill: LanguageSkill,
    val score: BigDecimal,
    val targetCefrLevel: CefrLevel,
    val rubricNotes: String,
    val assessedAt: Instant,
)
