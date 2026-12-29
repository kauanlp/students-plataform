package com.englishplatform.application.portal

import com.englishplatform.domain.billing.Invoice
import com.englishplatform.domain.curriculum.LessonAssignment
import com.englishplatform.domain.curriculum.Material
import com.englishplatform.domain.scheduling.LessonSession
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.domain.student.Student

data class StudentPortalView(
    val student: Student,
    val upcomingLessons: List<LessonSession>,
    val assignments: List<LessonAssignment>,
    val materials: List<Material>,
    val activeContracts: List<EnrollmentContract>,
    val totalRemainingCredits: Int,
    val financialHistory: List<Invoice>,
)
