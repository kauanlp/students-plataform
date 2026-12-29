package com.englishplatform.application.student

import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.LearningGoal
import com.englishplatform.domain.student.LessonChannel

data class RegisterStudentCommand(
    val fullName: String,
    val email: String,
    val phone: String?,
    val cefrLevel: CefrLevel,
    val learningGoal: LearningGoal,
    val timezone: String,
    val preferredChannel: LessonChannel,
)
