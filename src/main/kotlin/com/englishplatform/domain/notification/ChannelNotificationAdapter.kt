package com.englishplatform.domain.notification

interface ChannelNotificationAdapter {
    val channel: NotificationChannel
    fun isEnabled(): Boolean
    fun send(message: NotificationMessage): NotificationDeliveryResult
}
