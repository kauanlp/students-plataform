package com.englishplatform.domain.shared

import java.time.Instant
import java.util.UUID

sealed interface DomainEvent {
    val occurredAt: Instant
}

data class LessonScheduledEvent(
    val lessonId: UUID,
    val studentId: UUID,
    val scheduledStart: Instant,
    val scheduledEnd: Instant,
    val channel: String,
    override val occurredAt: Instant,
) : DomainEvent

data class LessonRescheduledEvent(
    val lessonId: UUID,
    val studentId: UUID,
    val previousStart: Instant,
    val newStart: Instant,
    val outOfPolicy: Boolean,
    val reason: String,
    val actor: String,
    override val occurredAt: Instant,
) : DomainEvent

data class LessonCancelledEvent(
    val lessonId: UUID,
    val studentId: UUID,
    val lateCancellation: Boolean,
    val outOfPolicyOverride: Boolean,
    val creditRefunded: Boolean,
    val makeupCreditGranted: Boolean,
    val reason: String,
    val actor: String,
    override val occurredAt: Instant,
) : DomainEvent

data class AttendanceRecordedEvent(
    val lessonId: UUID,
    val studentId: UUID,
    val attendanceStatus: String,
    val summary: String?,
    override val occurredAt: Instant,
) : DomainEvent

data class InvoiceGeneratedEvent(
    val invoiceId: UUID,
    val studentId: UUID,
    val amountMinorUnits: Long,
    val currency: String,
    override val occurredAt: Instant,
) : DomainEvent

data class InvoicePaidEvent(
    val invoiceId: UUID,
    val studentId: UUID,
    val amountMinorUnits: Long,
    val currency: String,
    val idempotencyKey: String?,
    val actor: String,
    override val occurredAt: Instant,
) : DomainEvent

data class InvoiceRefundedEvent(
    val invoiceId: UUID,
    val studentId: UUID,
    val amountMinorUnits: Long,
    val currency: String,
    val reason: String,
    val actor: String,
    override val occurredAt: Instant,
) : DomainEvent

data class DuplicateWebhookDetectedEvent(
    val idempotencyKey: String,
    val provider: String,
    val invoiceId: UUID?,
    override val occurredAt: Instant,
) : DomainEvent

data class CreditBalanceAdjustedEvent(
    val contractId: UUID,
    val studentId: UUID,
    val delta: Int,
    val balanceAfter: Int,
    val reason: String,
    val actor: String,
    override val occurredAt: Instant,
) : DomainEvent
