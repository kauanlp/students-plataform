package com.englishplatform.adapters.web.scheduling

import com.englishplatform.domain.scheduling.AttendanceStatus
import jakarta.validation.constraints.NotNull

data class RecordAttendanceRequest(
    @field:NotNull val attendanceStatus: AttendanceStatus,
    val postLessonSummary: String? = null,
)
