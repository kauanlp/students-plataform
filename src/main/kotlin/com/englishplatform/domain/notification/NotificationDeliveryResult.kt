package com.englishplatform.domain.notification

data class NotificationDeliveryResult(
    val channel: NotificationChannel,
    val delivered: Boolean,
    val detail: String,
)
