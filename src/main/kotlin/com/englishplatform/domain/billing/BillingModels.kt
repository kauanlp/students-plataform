package com.englishplatform.domain.billing

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.Money
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

enum class InvoiceStatus {
    PENDING,
    PAID,
    OVERDUE,
    WAIVED,
    REFUNDED;

    fun canTransitionTo(target: InvoiceStatus): Boolean = when (this) {
        PENDING -> target in setOf(PAID, OVERDUE, WAIVED)
        OVERDUE -> target in setOf(PAID, WAIVED)
        PAID -> target == REFUNDED
        WAIVED, REFUNDED -> false
    }
}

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

data class CreditLedgerEntry(
    val id: UUID,
    val contractId: UUID,
    val studentId: UUID,
    val delta: Int,
    val balanceAfter: Int,
    val reason: String,
    val referenceId: String?,
    val actor: String,
    val createdAt: Instant,
)

data class IdempotencyRecord(
    val idempotencyKey: String,
    val operationType: String,
    val resourceId: UUID,
    val createdAt: Instant,
)

data class MonthlyRevenueSummary(
    val yearMonth: YearMonth,
    val currency: String,
    val totalBilled: Money,
    val totalPaid: Money,
    val totalPending: Money,
    val totalOverdue: Money,
    val totalWaived: Money,
    val totalRefunded: Money,
    val overdueCount: Int,
    val delinquencyRatePercent: BigDecimal,
) {
    companion object {
        fun aggregate(
            yearMonth: YearMonth,
            currency: String,
            invoices: List<Invoice>,
            today: LocalDate,
        ): MonthlyRevenueSummary {
            val filtered = invoices.filter { it.amount.currency == currency }
            var paid = 0L
            var pending = 0L
            var overdue = 0L
            var waived = 0L
            var refunded = 0L
            var overdueCount = 0

            for (invoice in filtered) {
                val effectiveStatus = if (invoice.status == InvoiceStatus.PENDING && invoice.dueDate.isBefore(today)) {
                    InvoiceStatus.OVERDUE
                } else {
                    invoice.status
                }
                when (effectiveStatus) {
                    InvoiceStatus.PAID -> paid += invoice.amount.amountMinorUnits
                    InvoiceStatus.PENDING -> pending += invoice.amount.amountMinorUnits
                    InvoiceStatus.OVERDUE -> {
                        overdue += invoice.amount.amountMinorUnits
                        overdueCount++
                    }
                    InvoiceStatus.WAIVED -> waived += invoice.amount.amountMinorUnits
                    InvoiceStatus.REFUNDED -> refunded += invoice.amount.amountMinorUnits
                }
            }

            val billed = paid + pending + overdue
            val delinquencyRate = if (billed == 0L) {
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            } else {
                BigDecimal.valueOf(overdue)
                    .multiply(BigDecimal("100"))
                    .divide(BigDecimal.valueOf(billed), 2, RoundingMode.HALF_UP)
            }

            return MonthlyRevenueSummary(
                yearMonth = yearMonth,
                currency = currency,
                totalBilled = Money(billed, currency),
                totalPaid = Money(paid, currency),
                totalPending = Money(pending, currency),
                totalOverdue = Money(overdue, currency),
                totalWaived = Money(waived, currency),
                totalRefunded = Money(refunded, currency),
                overdueCount = overdueCount,
                delinquencyRatePercent = delinquencyRate,
            )
        }
    }
}
