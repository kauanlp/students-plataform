package com.englishplatform.application.billing

import com.englishplatform.domain.billing.CreditLedgerEntry
import com.englishplatform.domain.billing.CreditLedgerRepository
import com.englishplatform.domain.billing.InvoiceRepository
import com.englishplatform.domain.billing.MonthlyRevenueSummary
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DateTimeConverter
import java.time.YearMonth
import java.util.UUID

class GetMonthlyRevenueReportUseCase(
    private val invoiceRepository: InvoiceRepository,
    private val creditLedgerRepository: CreditLedgerRepository,
    private val clock: ClockPort,
) {
    fun revenueForMonth(yearMonth: YearMonth, currency: String): MonthlyRevenueSummary {
        val from = yearMonth.atDay(1)
        val to = yearMonth.atEndOfMonth()
        val invoices = invoiceRepository.findByDueDateBetween(from, to)
        val today = DateTimeConverter.utcDate(clock.now())
        return MonthlyRevenueSummary.aggregate(
            yearMonth = yearMonth,
            currency = currency.uppercase(),
            invoices = invoices,
            today = today,
        )
    }

    fun creditLedgerForStudent(studentId: UUID): List<CreditLedgerEntry> =
        creditLedgerRepository.findByStudentId(studentId)
}
