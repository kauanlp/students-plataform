package com.englishplatform.domain.assessment

import java.math.BigDecimal

data class SkillProgressSummary(
    val skill: LanguageSkill,
    val assessmentCount: Int,
    val firstScore: BigDecimal,
    val latestScore: BigDecimal,
    val averageScore: BigDecimal,
    val delta: BigDecimal,
)
