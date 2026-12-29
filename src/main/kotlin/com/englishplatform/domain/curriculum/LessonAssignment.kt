package com.englishplatform.domain.curriculum

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import java.time.Instant
import java.util.UUID

data class LessonAssignment(
    val id: UUID,
    val studentId: UUID,
    val lessonSessionId: UUID?,
    val materialId: UUID?,
    val title: String,
    val instructions: String,
    val dueAt: Instant?,
    val status: HomeworkStatus,
    val submissionNotes: String?,
    val teacherFeedback: String?,
    val submittedAt: Instant?,
    val reviewedAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    fun submit(notes: String, now: Instant): DomainResult<LessonAssignment> {
        if (!status.canTransitionTo(HomeworkStatus.SUBMITTED)) {
            return DomainError.InvalidStateTransition(
                entity = "LessonAssignment",
                fromState = status.name,
                toState = HomeworkStatus.SUBMITTED.name,
            ).asFailure()
        }
        if (notes.isBlank()) {
            return DomainError.ValidationError("submissionNotes", "Submission notes cannot be blank").asFailure()
        }
        return copy(
            status = HomeworkStatus.SUBMITTED,
            submissionNotes = notes.trim(),
            submittedAt = now,
            updatedAt = now,
        ).asSuccess()
    }

    fun review(feedback: String, now: Instant): DomainResult<LessonAssignment> {
        if (!status.canTransitionTo(HomeworkStatus.REVIEWED)) {
            return DomainError.InvalidStateTransition(
                entity = "LessonAssignment",
                fromState = status.name,
                toState = HomeworkStatus.REVIEWED.name,
            ).asFailure()
        }
        if (feedback.isBlank()) {
            return DomainError.ValidationError("teacherFeedback", "Teacher feedback cannot be blank").asFailure()
        }
        return copy(
            status = HomeworkStatus.REVIEWED,
            teacherFeedback = feedback.trim(),
            reviewedAt = now,
            updatedAt = now,
        ).asSuccess()
    }
}
