package com.englishplatform.domain.assessment

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.student.CefrLevel
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

enum class LanguageSkill {
    SPEAKING,
    LISTENING,
    READING,
    WRITING,
    GRAMMAR,
    VOCABULARY,
}

@JvmInline
value class SkillScore private constructor(val value: BigDecimal) {
    companion object {
        private val MIN = BigDecimal.ZERO
        private val MAX = BigDecimal("10.0")

        fun of(raw: BigDecimal): DomainResult<SkillScore> {
            if (raw < MIN || raw > MAX) {
                return DomainError.ValidationError(
                    field = "score",
                    message = "Skill score must be between 0.0 and 10.0, got $raw",
                ).asFailure()
            }
            return SkillScore(raw.setScale(1, RoundingMode.HALF_UP)).asSuccess()
        }

        fun fromPersisted(raw: BigDecimal): SkillScore =
            SkillScore(raw.setScale(1, RoundingMode.HALF_UP))
    }
}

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

data class SkillProgressSummary(
    val skill: LanguageSkill,
    val assessmentCount: Int,
    val firstScore: BigDecimal,
    val latestScore: BigDecimal,
    val averageScore: BigDecimal,
    val delta: BigDecimal,
)

data class StudentProgressTimeline(
    val studentId: UUID,
    val currentCefrLevel: CefrLevel,
    val skillSummaries: List<SkillProgressSummary>,
    val entries: List<SkillAssessment>,
) {
    companion object {
        fun build(
            studentId: UUID,
            currentCefrLevel: CefrLevel,
            assessments: List<SkillAssessment>,
        ): StudentProgressTimeline {
            val ordered = assessments.sortedBy { it.assessedAt }
            val summaries = ordered.groupBy { it.skill }
                .entries
                .sortedBy { it.key.ordinal }
                .map { (skill, items) ->
                    val first = items.first().score.value
                    val latest = items.last().score.value
                    val sum = items.fold(BigDecimal.ZERO) { acc, item -> acc + item.score.value }
                    val avg = sum.divide(BigDecimal.valueOf(items.size.toLong()), 2, RoundingMode.HALF_UP)
                    SkillProgressSummary(
                        skill = skill,
                        assessmentCount = items.size,
                        firstScore = first,
                        latestScore = latest,
                        averageScore = avg,
                        delta = (latest - first).setScale(1, RoundingMode.HALF_UP),
                    )
                }
            return StudentProgressTimeline(
                studentId = studentId,
                currentCefrLevel = currentCefrLevel,
                skillSummaries = summaries,
                entries = ordered,
            )
        }
    }
}
