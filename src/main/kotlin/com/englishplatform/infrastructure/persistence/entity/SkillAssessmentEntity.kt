package com.englishplatform.infrastructure.persistence.entity

import com.englishplatform.domain.assessment.LanguageSkill
import com.englishplatform.domain.student.CefrLevel
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "skill_assessments")
class SkillAssessmentEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "student_id", nullable = false)
    var studentId: UUID = UUID.randomUUID(),

    @Column(name = "lesson_session_id")
    var lessonSessionId: UUID? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "skill", nullable = false, length = 32)
    var skill: LanguageSkill = LanguageSkill.SPEAKING,

    @Column(name = "score", nullable = false, precision = 4, scale = 1)
    var score: BigDecimal = BigDecimal.ZERO,

    @Enumerated(EnumType.STRING)
    @Column(name = "target_cefr_level", nullable = false, length = 4)
    var targetCefrLevel: CefrLevel = CefrLevel.A1,

    @Column(name = "rubric_notes", nullable = false, columnDefinition = "TEXT")
    var rubricNotes: String = "",

    @Column(name = "assessed_at", nullable = false)
    var assessedAt: Instant = Instant.EPOCH,
)
