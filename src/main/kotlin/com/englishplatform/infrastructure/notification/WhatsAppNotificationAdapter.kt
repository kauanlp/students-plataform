package com.englishplatform.infrastructure.notification

import com.englishplatform.domain.notification.ChannelNotificationAdapter
import com.englishplatform.domain.notification.NotificationChannel
import com.englishplatform.domain.notification.NotificationDeliveryResult
import com.englishplatform.domain.notification.NotificationMessage
import com.englishplatform.infrastructure.config.PlatformConfig
import jakarta.enterprise.context.ApplicationScoped
import org.jboss.logging.Logger

@ApplicationScoped
class WhatsAppNotificationAdapter(
    private val config: PlatformConfig,
) : ChannelNotificationAdapter {
    private val log = Logger.getLogger(WhatsAppNotificationAdapter::class.java)
    override val channel: NotificationChannel = NotificationChannel.WHATSAPP

    override fun isEnabled(): Boolean = config.notifications().whatsappEnabled()

    override fun send(message: NotificationMessage): NotificationDeliveryResult {
        val phone = message.recipientPhone
            ?: return NotificationDeliveryResult(channel, delivered = false, detail = "Student has no phone number")
        log.infof("[WHATSAPP] To=%s Body='%s'", phone, message.body)
        return NotificationDeliveryResult(channel, delivered = true, detail = "Queued WhatsApp message to $phone")
    }
}
