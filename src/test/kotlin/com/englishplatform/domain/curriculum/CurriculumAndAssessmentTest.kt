package com.englishplatform.domain.curriculum

import com.englishplatform.FixedClock
import com.englishplatform.domain.assessment.LanguageSkill
import com.englishplatform.domain.assessment.SkillAssessment
import com.englishplatform.domain.assessment.SkillScore
import com.englishplatform.domain.assessment.StudentProgressTimeline
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.student.CefrLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.temporal.ChronoUnit
import java.util.UUID

class CurriculumAndAssessmentTest {

    private val clock = FixedClock()

    @Test
    fun `homework follows strict PENDING to SUBMITTED to REVIEWED transitions`() {
        val now = clock.now()
        val assignment = LessonAssignment(
            id = UUID.randomUUID(),
            studentId = UUID.randomUUID(),
            lessonSessionId = null,
            materialId = null,
            title = "Business email draft",
            instructions = "Write a polite follow-up email",
            dueAt = now.plus(3, ChronoUnit.DAYS),
            status = HomeworkStatus.PENDING,
            submissionNotes = null,
            teacherFeedback = null,
            submittedAt = null,
            reviewedAt = null,
            createdAt = now,
            updatedAt = now,
        )

        val prematureReview = assignment.review("Good job", now)
        assertInstanceOf(DomainError.InvalidStateTransition::class.java, prematureReview.errorOrNull())

        val submitted = assignment.submit("Attached my draft email", now).getOrNull()!!
        assertEquals(HomeworkStatus.SUBMITTED, submitted.status)

        val reviewed = submitted.review("Great tone; check preposition in paragraph 2", now).getOrNull()!!
        assertEquals(HomeworkStatus.REVIEWED, reviewed.status)

        val doubleReview = reviewed.review("Again", now)
        assertInstanceOf(DomainError.InvalidStateTransition::class.java, doubleReview.errorOrNull())
    }

    @Test
    fun `skill score validates bounds and timeline calculates averages and deltas`() {
        assertInstanceOf(DomainError.ValidationError::class.java, SkillScore.of(BigDecimal("10.5")).errorOrNull())
        assertInstanceOf(DomainError.ValidationError::class.java, SkillScore.of(BigDecimal("-0.1")).errorOrNull())

        val studentId = UUID.randomUUID()
        val t1 = clock.now()
        val t2 = t1.plus(14, ChronoUnit.DAYS)
        val assessments = listOf(
            SkillAssessment(
                id = UUID.randomUUID(),
                studentId = studentId,
                lessonSessionId = null,
                skill = LanguageSkill.SPEAKING,
                score = SkillScore.of(BigDecimal("6.5")).getOrNull()!!,
                targetCefrLevel = CefrLevel.B1,
                rubricNotes = "Hesitation on past tense",
                assessedAt = t1,
            ),
            SkillAssessment(
                id = UUID.randomUUID(),
                studentId = studentId,
                lessonSessionId = null,
                skill = LanguageSkill.SPEAKING,
                score = SkillScore.of(BigDecimal("8.0")).getOrNull()!!,
                targetCefrLevel = CefrLevel.B2,
                rubricNotes = "Fluent storytelling",
                assessedAt = t2,
            ),
            SkillAssessment(
                id = UUID.randomUUID(),
                studentId = studentId,
                lessonSessionId = null,
                skill = LanguageSkill.LISTENING,
                score = SkillScore.of(BigDecimal("7.5")).getOrNull()!!,
                targetCefrLevel = CefrLevel.B1,
                rubricNotes = "Understood native podcast",
                assessedAt = t2,
            ),
        )

        val timeline = StudentProgressTimeline.build(studentId, CefrLevel.B1, assessments)
        assertEquals(2, timeline.skillSummaries.size)
        val speaking = timeline.skillSummaries.first { it.skill == LanguageSkill.SPEAKING }
        assertEquals(2, speaking.assessmentCount)
        assertEquals(BigDecimal("7.25"), speaking.averageScore)
        assertEquals(BigDecimal("1.5"), speaking.delta)
    }
}
