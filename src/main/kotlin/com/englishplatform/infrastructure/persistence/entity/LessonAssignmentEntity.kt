package com.englishplatform.infrastructure.persistence.entity

import com.englishplatform.domain.curriculum.HomeworkStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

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
