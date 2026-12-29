package com.englishplatform.domain.notification

import java.time.Instant
import java.util.UUID

data class NotificationMessage(
    val id: UUID = UUID.randomUUID(),
    val recipientStudentId: UUID,
    val recipientEmail: String,
    val recipientPhone: String?,
    val subject: String,
    val body: String,
    val metadata: Map<String, String> = emptyMap(),
    val createdAt: Instant,
)
