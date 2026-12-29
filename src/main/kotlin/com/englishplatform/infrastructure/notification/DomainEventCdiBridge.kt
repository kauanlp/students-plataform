package com.englishplatform.infrastructure.notification

import com.englishplatform.application.events.AuditTrailEventHandler
import com.englishplatform.application.events.NotificationEventHandler
import com.englishplatform.domain.shared.DomainEvent
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Observes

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
