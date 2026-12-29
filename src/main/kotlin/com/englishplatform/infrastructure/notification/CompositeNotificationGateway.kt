package com.englishplatform.infrastructure.notification

import com.englishplatform.domain.notification.ChannelNotificationAdapter
import com.englishplatform.domain.notification.NotificationDeliveryResult
import com.englishplatform.domain.notification.NotificationGateway
import com.englishplatform.domain.notification.NotificationMessage
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.inject.Instance
import java.util.concurrent.CopyOnWriteArrayList

@ApplicationScoped
class CompositeNotificationGateway(
    private val adapters: Instance<ChannelNotificationAdapter>,
) : NotificationGateway {
    val dispatchedHistory: MutableList<NotificationMessage> = CopyOnWriteArrayList()

    override fun dispatch(message: NotificationMessage): List<NotificationDeliveryResult> {
        dispatchedHistory.add(message)
        return adapters
            .filter { it.isEnabled() }
            .map { it.send(message) }
    }
}
