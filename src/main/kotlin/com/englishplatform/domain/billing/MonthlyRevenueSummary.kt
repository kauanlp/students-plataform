package com.englishplatform.domain.billing

import com.englishplatform.domain.shared.Money
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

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
