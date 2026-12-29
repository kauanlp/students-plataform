package com.englishplatform.infrastructure.notification

import com.englishplatform.domain.notification.ChannelNotificationAdapter
import com.englishplatform.domain.notification.NotificationChannel
import com.englishplatform.domain.notification.NotificationDeliveryResult
import com.englishplatform.domain.notification.NotificationMessage
import com.englishplatform.infrastructure.config.PlatformConfig
import jakarta.enterprise.context.ApplicationScoped
import org.jboss.logging.Logger

@ApplicationScoped
class EmailNotificationAdapter(
    private val config: PlatformConfig,
) : ChannelNotificationAdapter {
    private val log = Logger.getLogger(EmailNotificationAdapter::class.java)
    override val channel: NotificationChannel = NotificationChannel.EMAIL

    override fun isEnabled(): Boolean = config.notifications().emailEnabled()

    override fun send(message: NotificationMessage): NotificationDeliveryResult {
        log.infof("[EMAIL] To=%s Subject='%s' Body='%s'", message.recipientEmail, message.subject, message.body)
        return NotificationDeliveryResult(channel, delivered = true, detail = "Queued email to ${message.recipientEmail}")
    }
}
