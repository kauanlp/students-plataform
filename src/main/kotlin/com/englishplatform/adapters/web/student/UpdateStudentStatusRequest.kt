package com.englishplatform.adapters.web.student

import com.englishplatform.domain.student.StudentStatus
import jakarta.validation.constraints.NotNull

data class UpdateStudentStatusRequest(
    @field:NotNull val status: StudentStatus,
)
