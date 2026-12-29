package com.englishplatform.domain.notification

import java.time.Instant
import java.util.UUID

enum class NotificationChannel {
    EMAIL,
    WHATSAPP,
    WEBHOOK,
}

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

data class NotificationDeliveryResult(
    val channel: NotificationChannel,
    val delivered: Boolean,
    val detail: String,
)

interface ChannelNotificationAdapter {
    val channel: NotificationChannel
    fun isEnabled(): Boolean
    fun send(message: NotificationMessage): NotificationDeliveryResult
}

interface NotificationGateway {
    fun dispatch(message: NotificationMessage): List<NotificationDeliveryResult>
}
