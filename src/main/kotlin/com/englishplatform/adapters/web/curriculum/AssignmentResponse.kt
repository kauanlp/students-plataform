package com.englishplatform.adapters.web.curriculum

import com.englishplatform.domain.curriculum.HomeworkStatus
import java.time.Instant
import java.util.UUID

data class AssignmentResponse(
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
)
