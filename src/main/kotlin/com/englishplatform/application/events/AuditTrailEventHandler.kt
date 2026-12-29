package com.englishplatform.application.events

import com.englishplatform.domain.audit.AuditAction
import com.englishplatform.domain.audit.AuditLogEntry
import com.englishplatform.domain.audit.AuditLogRepository
import com.englishplatform.domain.shared.CreditBalanceAdjustedEvent
import com.englishplatform.domain.shared.DomainEvent
import com.englishplatform.domain.shared.DuplicateWebhookDetectedEvent
import com.englishplatform.domain.shared.InvoicePaidEvent
import com.englishplatform.domain.shared.InvoiceRefundedEvent
import com.englishplatform.domain.shared.LessonCancelledEvent
import com.englishplatform.domain.shared.LessonRescheduledEvent
import java.util.UUID

class AuditTrailEventHandler(
    private val auditLogRepository: AuditLogRepository,
) {
    fun handle(event: DomainEvent) {
        val entry = when (event) {
            is LessonRescheduledEvent -> if (event.outOfPolicy) {
                AuditLogEntry(
                    id = UUID.randomUUID(),
                    action = AuditAction.OUT_OF_POLICY_RESCHEDULE,
                    entityType = "LessonSession",
                    entityId = event.lessonId.toString(),
                    actor = event.actor,
                    reason = event.reason,
                    metadata = mapOf(
                        "studentId" to event.studentId.toString(),
                        "previousStart" to event.previousStart.toString(),
                        "newStart" to event.newStart.toString(),
                    ),
                    occurredAt = event.occurredAt,
                )
            } else null

            is LessonCancelledEvent -> if (event.outOfPolicyOverride) {
                AuditLogEntry(
                    id = UUID.randomUUID(),
                    action = AuditAction.OUT_OF_POLICY_CANCEL,
                    entityType = "LessonSession",
                    entityId = event.lessonId.toString(),
                    actor = event.actor,
                    reason = event.reason,
                    metadata = mapOf(
                        "studentId" to event.studentId.toString(),
                        "creditRefunded" to event.creditRefunded.toString(),
                        "makeupCreditGranted" to event.makeupCreditGranted.toString(),
                    ),
                    occurredAt = event.occurredAt,
                )
            } else null

            is InvoiceRefundedEvent -> AuditLogEntry(
                id = UUID.randomUUID(),
                action = AuditAction.INVOICE_REFUND,
                entityType = "Invoice",
                entityId = event.invoiceId.toString(),
                actor = event.actor,
                reason = event.reason,
                metadata = mapOf(
                    "studentId" to event.studentId.toString(),
                    "amountMinorUnits" to event.amountMinorUnits.toString(),
                    "currency" to event.currency,
                ),
                occurredAt = event.occurredAt,
            )

            is InvoicePaidEvent -> AuditLogEntry(
                id = UUID.randomUUID(),
                action = AuditAction.PAYMENT_CONFIRMED,
                entityType = "Invoice",
                entityId = event.invoiceId.toString(),
                actor = event.actor,
                reason = "Payment confirmed",
                metadata = buildMap {
                    put("studentId", event.studentId.toString())
                    put("amountMinorUnits", event.amountMinorUnits.toString())
                    put("currency", event.currency)
                    event.idempotencyKey?.let { put("idempotencyKey", it) }
                },
                occurredAt = event.occurredAt,
            )

            is DuplicateWebhookDetectedEvent -> AuditLogEntry(
                id = UUID.randomUUID(),
                action = AuditAction.WEBHOOK_DUPLICATE_IGNORED,
                entityType = "Invoice",
                entityId = event.invoiceId?.toString() ?: event.idempotencyKey,
                actor = "webhook:${event.provider}",
                reason = "Duplicate payment webhook safely ignored",
                metadata = mapOf(
                    "idempotencyKey" to event.idempotencyKey,
                    "provider" to event.provider,
                ),
                occurredAt = event.occurredAt,
            )

            is CreditBalanceAdjustedEvent -> AuditLogEntry(
                id = UUID.randomUUID(),
                action = AuditAction.CREDIT_BALANCE_ADJUSTMENT,
                entityType = "EnrollmentContract",
                entityId = event.contractId.toString(),
                actor = event.actor,
                reason = event.reason,
                metadata = mapOf(
                    "studentId" to event.studentId.toString(),
                    "delta" to event.delta.toString(),
                    "balanceAfter" to event.balanceAfter.toString(),
                ),
                occurredAt = event.occurredAt,
            )

            else -> null
        }

        if (entry != null) {
            auditLogRepository.save(entry)
        }
    }
}
