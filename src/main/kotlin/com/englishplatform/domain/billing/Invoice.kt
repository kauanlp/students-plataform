package com.englishplatform.domain.billing

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.Money
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class Invoice(
    val id: UUID,
    val studentId: UUID,
    val contractId: UUID?,
    val description: String,
    val amount: Money,
    val dueDate: LocalDate,
    val status: InvoiceStatus,
    val paymentProofUrl: String?,
    val notes: String?,
    val paidAt: Instant?,
    val idempotencyKey: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    fun markPaid(
        paymentProofUrl: String?,
        notes: String?,
        idempotencyKey: String?,
        now: Instant,
    ): DomainResult<Invoice> {
        if (!status.canTransitionTo(InvoiceStatus.PAID)) {
            return DomainError.InvalidStateTransition(
                entity = "Invoice",
                fromState = status.name,
                toState = InvoiceStatus.PAID.name,
            ).asFailure()
        }
        return copy(
            status = InvoiceStatus.PAID,
            paymentProofUrl = paymentProofUrl?.trim()?.takeIf { it.isNotEmpty() } ?: this.paymentProofUrl,
            notes = notes?.trim()?.takeIf { it.isNotEmpty() } ?: this.notes,
            paidAt = now,
            idempotencyKey = idempotencyKey?.trim()?.takeIf { it.isNotEmpty() } ?: this.idempotencyKey,
            updatedAt = now,
        ).asSuccess()
    }

    fun markOverdue(now: Instant): DomainResult<Invoice> {
        if (!status.canTransitionTo(InvoiceStatus.OVERDUE)) {
            return DomainError.InvalidStateTransition(
                entity = "Invoice",
                fromState = status.name,
                toState = InvoiceStatus.OVERDUE.name,
            ).asFailure()
        }
        return copy(status = InvoiceStatus.OVERDUE, updatedAt = now).asSuccess()
    }

    fun waive(reason: String, now: Instant): DomainResult<Invoice> {
        if (reason.isBlank()) {
            return DomainError.ValidationError("reason", "Waive reason cannot be blank").asFailure()
        }
        if (!status.canTransitionTo(InvoiceStatus.WAIVED)) {
            return DomainError.InvalidStateTransition(
                entity = "Invoice",
                fromState = status.name,
                toState = InvoiceStatus.WAIVED.name,
            ).asFailure()
        }
        return copy(
            status = InvoiceStatus.WAIVED,
            notes = reason.trim(),
            updatedAt = now,
        ).asSuccess()
    }

    fun refund(reason: String, now: Instant): DomainResult<Invoice> {
        if (reason.isBlank()) {
            return DomainError.ValidationError("reason", "Refund reason cannot be blank").asFailure()
        }
        if (!status.canTransitionTo(InvoiceStatus.REFUNDED)) {
            return DomainError.InvalidStateTransition(
                entity = "Invoice",
                fromState = status.name,
                toState = InvoiceStatus.REFUNDED.name,
            ).asFailure()
        }
        return copy(
            status = InvoiceStatus.REFUNDED,
            notes = reason.trim(),
            updatedAt = now,
        ).asSuccess()
    }
}
