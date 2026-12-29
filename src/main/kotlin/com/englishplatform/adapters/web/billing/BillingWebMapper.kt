package com.englishplatform.adapters.web.billing

import com.englishplatform.application.billing.PaymentWebhookOutcome
import com.englishplatform.domain.billing.Invoice
import com.englishplatform.domain.billing.MonthlyRevenueSummary

object BillingWebMapper {
    fun toResponse(invoice: Invoice): InvoiceResponse = InvoiceResponse(
        id = invoice.id,
        studentId = invoice.studentId,
        contractId = invoice.contractId,
        description = invoice.description,
        amount = invoice.amount.toMajorUnits(),
        currency = invoice.amount.currency,
        dueDate = invoice.dueDate,
        status = invoice.status,
        paymentProofUrl = invoice.paymentProofUrl,
        notes = invoice.notes,
        paidAt = invoice.paidAt,
        idempotencyKey = invoice.idempotencyKey,
    )

    fun toResponse(outcome: PaymentWebhookOutcome): PaymentWebhookResponse = PaymentWebhookResponse(
        invoice = toResponse(outcome.invoice),
        duplicateIgnored = outcome.duplicateIgnored,
    )

    fun toResponse(summary: MonthlyRevenueSummary): MonthlyRevenueResponse = MonthlyRevenueResponse(
        yearMonth = summary.yearMonth.toString(),
        currency = summary.currency,
        totalBilled = summary.totalBilled.toMajorUnits(),
        totalPaid = summary.totalPaid.toMajorUnits(),
        totalPending = summary.totalPending.toMajorUnits(),
        totalOverdue = summary.totalOverdue.toMajorUnits(),
        totalWaived = summary.totalWaived.toMajorUnits(),
        totalRefunded = summary.totalRefunded.toMajorUnits(),
        overdueCount = summary.overdueCount,
        delinquencyRatePercent = summary.delinquencyRatePercent,
    )
}
