package com.englishplatform.adapters.web.student

import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.LessonChannel
import java.time.Instant
import java.util.UUID

data class ClassGroupResponse(
    val id: UUID,
    val name: String,
    val cefrLevel: CefrLevel,
    val channel: LessonChannel,
    val maxStudents: Int,
    val memberStudentIds: Set<UUID>,
    val active: Boolean,
    val createdAt: Instant,
)
