package com.englishplatform.domain.shared

import java.time.Instant
import java.util.UUID

data class LessonScheduledEvent(
    val lessonId: UUID,
    val studentId: UUID,
    val scheduledStart: Instant,
    val scheduledEnd: Instant,
    val channel: String,
    override val occurredAt: Instant,
) : DomainEvent
