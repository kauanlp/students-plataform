package com.englishplatform.infrastructure.notification

import com.englishplatform.application.events.AuditTrailEventHandler
import com.englishplatform.application.events.NotificationEventHandler
import com.englishplatform.domain.audit.AuditLogRepository
import com.englishplatform.domain.notification.ChannelNotificationAdapter
import com.englishplatform.domain.notification.NotificationChannel
import com.englishplatform.domain.notification.NotificationDeliveryResult
import com.englishplatform.domain.notification.NotificationGateway
import com.englishplatform.domain.notification.NotificationMessage
import com.englishplatform.domain.shared.DomainEvent
import com.englishplatform.domain.student.StudentRepository
import com.englishplatform.infrastructure.config.PlatformConfig
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Observes
import jakarta.enterprise.inject.Instance
import jakarta.enterprise.inject.Produces
import org.jboss.logging.Logger
import java.util.concurrent.CopyOnWriteArrayList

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

@ApplicationScoped
class DomainEventHandlersProducer {
    @Produces
    @ApplicationScoped
    fun auditTrailEventHandler(auditLogRepository: AuditLogRepository) =
        AuditTrailEventHandler(auditLogRepository)

    @Produces
    @ApplicationScoped
    fun notificationEventHandler(
        studentRepository: StudentRepository,
        notificationGateway: NotificationGateway,
    ) = NotificationEventHandler(studentRepository, notificationGateway)
}

@ApplicationScoped
class DomainEventCdiBridge(
    private val auditTrailEventHandler: AuditTrailEventHandler,
    private val notificationEventHandler: NotificationEventHandler,
) {
    fun onDomainEvent(@Observes event: DomainEvent) {
        auditTrailEventHandler.handle(event)
        notificationEventHandler.handle(event)
    }
}
