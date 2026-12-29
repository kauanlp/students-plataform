package com.englishplatform.infrastructure.persistence.entity

import com.englishplatform.domain.assessment.LanguageSkill
import com.englishplatform.domain.curriculum.HomeworkStatus
import com.englishplatform.domain.curriculum.MaterialType
import com.englishplatform.domain.student.CefrLevel
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OrderColumn
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "study_tracks")
class StudyTrackEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "title", nullable = false, length = 180)
    var title: String = "",

    @Enumerated(EnumType.STRING)
    @Column(name = "cefr_level", nullable = false, length = 4)
    var cefrLevel: CefrLevel = CefrLevel.A1,

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    var description: String = "",

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "study_track_topics", joinColumns = [JoinColumn(name = "track_id")])
    @OrderColumn(name = "topic_order")
    @Column(name = "topic_title", nullable = false, length = 200)
    var topics: MutableList<String> = mutableListOf(),

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,
)

@Entity
@Table(name = "materials")
class MaterialEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "title", nullable = false, length = 200)
    var title: String = "",

    @Enumerated(EnumType.STRING)
    @Column(name = "material_type", nullable = false, length = 32)
    var materialType: MaterialType = MaterialType.LINK,

    @Column(name = "resource_url", nullable = false, length = 512)
    var resourceUrl: String = "",

    @Enumerated(EnumType.STRING)
    @Column(name = "cefr_level", nullable = false, length = 4)
    var cefrLevel: CefrLevel = CefrLevel.A1,

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "material_tags", joinColumns = [JoinColumn(name = "material_id")])
    @Column(name = "tag", nullable = false, length = 64)
    var tags: MutableSet<String> = mutableSetOf(),

    @Column(name = "description", columnDefinition = "TEXT")
    var description: String? = null,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,
)

@Entity
@Table(name = "lesson_assignments")
class LessonAssignmentEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "student_id", nullable = false)
    var studentId: UUID = UUID.randomUUID(),

    @Column(name = "lesson_session_id")
    var lessonSessionId: UUID? = null,

    @Column(name = "material_id")
    var materialId: UUID? = null,

    @Column(name = "title", nullable = false, length = 200)
    var title: String = "",

    @Column(name = "instructions", nullable = false, columnDefinition = "TEXT")
    var instructions: String = "",

    @Column(name = "due_at")
    var dueAt: Instant? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    var status: HomeworkStatus = HomeworkStatus.PENDING,

    @Column(name = "submission_notes", columnDefinition = "TEXT")
    var submissionNotes: String? = null,

    @Column(name = "teacher_feedback", columnDefinition = "TEXT")
    var teacherFeedback: String? = null,

    @Column(name = "submitted_at")
    var submittedAt: Instant? = null,

    @Column(name = "reviewed_at")
    var reviewedAt: Instant? = null,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.EPOCH,
)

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
