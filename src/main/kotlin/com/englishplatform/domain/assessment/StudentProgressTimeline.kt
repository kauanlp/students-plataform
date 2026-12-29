package com.englishplatform.domain.assessment

import com.englishplatform.domain.student.CefrLevel
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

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
