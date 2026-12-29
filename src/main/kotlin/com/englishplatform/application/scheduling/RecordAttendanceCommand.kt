package com.englishplatform.application.scheduling

import com.englishplatform.domain.scheduling.AttendanceStatus
import java.util.UUID

data class RecordAttendanceCommand(
    val lessonId: UUID,
    val attendanceStatus: AttendanceStatus,
    val postLessonSummary: String? = null,
)
