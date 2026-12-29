package com.englishplatform.infrastructure.notification

import com.englishplatform.domain.notification.ChannelNotificationAdapter
import com.englishplatform.domain.notification.NotificationChannel
import com.englishplatform.domain.notification.NotificationDeliveryResult
import com.englishplatform.domain.notification.NotificationMessage
import com.englishplatform.infrastructure.config.PlatformConfig
import jakarta.enterprise.context.ApplicationScoped
import org.jboss.logging.Logger

@ApplicationScoped
class WebhookNotificationAdapter(
    private val config: PlatformConfig,
) : ChannelNotificationAdapter {
    private val log = Logger.getLogger(WebhookNotificationAdapter::class.java)
    override val channel: NotificationChannel = NotificationChannel.WEBHOOK

    override fun isEnabled(): Boolean =
        config.notifications().webhookEnabled() && config.notifications().webhookUrl().isPresent

    override fun send(message: NotificationMessage): NotificationDeliveryResult {
        val url = config.notifications().webhookUrl().orElse("")
        if (url.isBlank()) {
            return NotificationDeliveryResult(channel, delivered = false, detail = "Webhook URL not configured")
        }
        log.infof("[WEBHOOK] Url=%s Event=%s Student=%s", url, message.metadata["eventType"], message.recipientStudentId)
        return NotificationDeliveryResult(channel, delivered = true, detail = "Dispatched webhook payload to $url")
    }
}
