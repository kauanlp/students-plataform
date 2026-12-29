package com.englishplatform.adapters.web.student

import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.LearningGoal
import com.englishplatform.domain.student.LessonChannel
import com.englishplatform.domain.student.StudentStatus
import java.time.Instant
import java.util.UUID

data class StudentResponse(
    val id: UUID,
    val fullName: String,
    val email: String,
    val phone: String?,
    val cefrLevel: CefrLevel,
    val learningGoal: LearningGoal,
    val timezone: String,
    val preferredChannel: LessonChannel,
    val status: StudentStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
)
