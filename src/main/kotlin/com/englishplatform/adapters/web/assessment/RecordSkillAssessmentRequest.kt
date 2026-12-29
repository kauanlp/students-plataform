package com.englishplatform.adapters.web.assessment

import com.englishplatform.domain.assessment.LanguageSkill
import com.englishplatform.domain.student.CefrLevel
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotNull
import java.math.BigDecimal
import java.util.UUID

data class RecordSkillAssessmentRequest(
    @field:NotNull val studentId: UUID,
    val lessonSessionId: UUID? = null,
    @field:NotNull val skill: LanguageSkill,
    @field:NotNull @field:DecimalMin("0.0") @field:DecimalMax("10.0") val score: BigDecimal,
    val targetCefrLevel: CefrLevel? = null,
    val rubricNotes: String = "",
)
