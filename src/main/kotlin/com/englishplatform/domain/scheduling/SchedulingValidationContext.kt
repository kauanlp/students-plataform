package com.englishplatform.domain.scheduling

import com.englishplatform.domain.shared.TimeInterval
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.domain.student.Student
import java.time.Instant
import java.util.UUID

data class SchedulingValidationContext(
    val student: Student,
    val contract: EnrollmentContract?,
    val intervals: List<TimeInterval>,
    val now: Instant,
    val requiredCredits: Int = intervals.size,
    val excludeLessonId: UUID? = null,
    val allowAdvanceOverride: Boolean = false,
)
