package com.englishplatform.domain.notification

interface NotificationGateway {
    fun dispatch(message: NotificationMessage): List<NotificationDeliveryResult>
}
