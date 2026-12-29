package com.englishplatform.adapters.web.scheduling

import com.englishplatform.domain.student.LessonChannel
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import java.time.Instant
import java.util.UUID

data class ScheduleSingleLessonRequest(
    @field:NotNull val studentId: UUID,
    val contractId: UUID? = null,
    val classGroupId: UUID? = null,
    @field:NotNull val startUtc: Instant,
    @field:Min(30) @field:Max(180) val durationMinutes: Long = 60L,
    val channel: LessonChannel? = null,
    val meetingUrl: String? = null,
)
