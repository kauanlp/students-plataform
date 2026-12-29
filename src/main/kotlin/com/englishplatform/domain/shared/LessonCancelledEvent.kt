package com.englishplatform.domain.shared

import java.time.Instant
import java.util.UUID

data class LessonCancelledEvent(
    val lessonId: UUID,
    val studentId: UUID,
    val lateCancellation: Boolean,
    val outOfPolicyOverride: Boolean,
    val creditRefunded: Boolean,
    val makeupCreditGranted: Boolean,
    val reason: String,
    val actor: String,
    override val occurredAt: Instant,
) : DomainEvent
