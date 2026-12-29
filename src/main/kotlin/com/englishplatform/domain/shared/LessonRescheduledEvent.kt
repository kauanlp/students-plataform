package com.englishplatform.domain.shared

import java.time.Instant
import java.util.UUID

data class LessonRescheduledEvent(
    val lessonId: UUID,
    val studentId: UUID,
    val previousStart: Instant,
    val newStart: Instant,
    val outOfPolicy: Boolean,
    val reason: String,
    val actor: String,
    override val occurredAt: Instant,
) : DomainEvent
