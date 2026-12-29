package com.englishplatform.application.events

import com.englishplatform.domain.notification.NotificationGateway
import com.englishplatform.domain.notification.NotificationMessage
import com.englishplatform.domain.shared.DateTimeConverter
import com.englishplatform.domain.shared.DomainEvent
import com.englishplatform.domain.shared.InvoiceGeneratedEvent
import com.englishplatform.domain.shared.InvoicePaidEvent
import com.englishplatform.domain.shared.LessonCancelledEvent
import com.englishplatform.domain.shared.LessonRescheduledEvent
import com.englishplatform.domain.shared.LessonScheduledEvent
import com.englishplatform.domain.shared.Money
import com.englishplatform.domain.student.StudentRepository
import java.util.UUID

class NotificationEventHandler(
    private val studentRepository: StudentRepository,
    private val notificationGateway: NotificationGateway,
) {
    fun handle(event: DomainEvent) {
        when (event) {
            is LessonScheduledEvent -> notifyStudent(
                studentId = event.studentId,
                subject = "Lesson confirmed",
                bodyBuilder = { zone ->
                    val localStart = DateTimeConverter.formatInZone(event.scheduledStart, zone)
                    "Your English lesson is confirmed for $localStart via ${event.channel}."
                },
                metadata = mapOf("eventType" to "LESSON_SCHEDULED", "lessonId" to event.lessonId.toString()),
                event = event,
            )

            is LessonRescheduledEvent -> notifyStudent(
                studentId = event.studentId,
                subject = "Lesson rescheduled",
                bodyBuilder = { zone ->
                    val newLocal = DateTimeConverter.formatInZone(event.newStart, zone)
                    "Your English lesson has been rescheduled to $newLocal."
                },
                metadata = mapOf("eventType" to "LESSON_RESCHEDULED", "lessonId" to event.lessonId.toString()),
                event = event,
            )

            is LessonCancelledEvent -> notifyStudent(
                studentId = event.studentId,
                subject = "Lesson cancelled",
                bodyBuilder = {
                    val outcome = when {
                        event.creditRefunded -> "Your lesson credit was refunded."
                        event.makeupCreditGranted -> "A makeup credit has been issued."
                        else -> "Cancellation occurred within the late-notice window."
                    }
                    "Your English lesson was cancelled. $outcome"
                },
                metadata = mapOf("eventType" to "LESSON_CANCELLED", "lessonId" to event.lessonId.toString()),
                event = event,
            )

            is InvoiceGeneratedEvent -> notifyStudent(
                studentId = event.studentId,
                subject = "New invoice available",
                bodyBuilder = {
                    val amount = Money(event.amountMinorUnits, event.currency).toMajorUnits()
                    "A new invoice of ${event.currency} $amount has been generated."
                },
                metadata = mapOf("eventType" to "INVOICE_GENERATED", "invoiceId" to event.invoiceId.toString()),
                event = event,
            )

            is InvoicePaidEvent -> notifyStudent(
                studentId = event.studentId,
                subject = "Payment received",
                bodyBuilder = {
                    val amount = Money(event.amountMinorUnits, event.currency).toMajorUnits()
                    "We received your payment of ${event.currency} $amount. Thank you!"
                },
                metadata = mapOf("eventType" to "INVOICE_PAID", "invoiceId" to event.invoiceId.toString()),
                event = event,
            )

            else -> Unit
        }
    }

    private fun notifyStudent(
        studentId: UUID,
        subject: String,
        bodyBuilder: (java.time.ZoneId) -> String,
        metadata: Map<String, String>,
        event: DomainEvent,
    ) {
        val student = studentRepository.findById(studentId) ?: return
        val message = NotificationMessage(
            recipientStudentId = student.id,
            recipientEmail = student.email,
            recipientPhone = student.phone,
            subject = subject,
            body = bodyBuilder(student.timezone),
            metadata = metadata,
            createdAt = event.occurredAt,
        )
        notificationGateway.dispatch(message)
    }
}
