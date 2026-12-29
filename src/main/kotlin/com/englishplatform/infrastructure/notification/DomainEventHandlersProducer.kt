package com.englishplatform.infrastructure.notification

import com.englishplatform.application.events.AuditTrailEventHandler
import com.englishplatform.application.events.NotificationEventHandler
import com.englishplatform.domain.audit.AuditLogRepository
import com.englishplatform.domain.notification.NotificationGateway
import com.englishplatform.domain.student.StudentRepository
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.inject.Produces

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
