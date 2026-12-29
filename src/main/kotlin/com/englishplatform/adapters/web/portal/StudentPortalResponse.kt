package com.englishplatform.adapters.web.portal

import com.englishplatform.adapters.web.billing.InvoiceResponse
import com.englishplatform.adapters.web.curriculum.AssignmentResponse
import com.englishplatform.adapters.web.scheduling.LessonResponse
import com.englishplatform.adapters.web.student.ContractResponse
import com.englishplatform.adapters.web.student.StudentResponse
import com.englishplatform.domain.curriculum.Material

data class StudentPortalResponse(
    val student: StudentResponse,
    val upcomingLessons: List<LessonResponse>,
    val assignments: List<AssignmentResponse>,
    val materials: List<Material>,
    val activeContracts: List<ContractResponse>,
    val totalRemainingCredits: Int,
    val financialHistory: List<InvoiceResponse>,
)
