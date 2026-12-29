package com.englishplatform.adapters.web.student

import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.LearningGoal
import com.englishplatform.domain.student.LessonChannel
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull

data class RegisterStudentRequest(
    @field:NotBlank val fullName: String,
    @field:NotBlank @field:Email val email: String,
    val phone: String? = null,
    @field:NotNull val cefrLevel: CefrLevel,
    @field:NotNull val learningGoal: LearningGoal,
    @field:NotBlank val timezone: String,
    @field:NotNull val preferredChannel: LessonChannel,
)
