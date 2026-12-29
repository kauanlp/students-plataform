package com.englishplatform.application.billing

import com.englishplatform.domain.billing.Invoice
import com.englishplatform.domain.billing.InvoiceRepository
import com.englishplatform.domain.billing.InvoiceStatus
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainEventPublisher
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.InvoiceRefundedEvent
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import java.time.YearMonth
import java.util.UUID

class ManageInvoiceLifecycleUseCase(
    private val invoiceRepository: InvoiceRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
    private val eventPublisher: DomainEventPublisher,
) {
    fun waive(invoiceId: UUID, reason: String): DomainResult<Invoice> =
        transactionRunner.inTransaction {
            val invoice = invoiceRepository.findById(invoiceId)
                ?: return@inTransaction DomainError.NotFound("Invoice", invoiceId.toString()).asFailure()
            invoice.waive(reason, clock.now()).flatMap { waived ->
                invoiceRepository.save(waived).asSuccess()
            }
        }

    fun refund(invoiceId: UUID, reason: String, actor: String): DomainResult<Invoice> =
        transactionRunner.inTransaction {
            val now = clock.now()
            val invoice = invoiceRepository.findById(invoiceId)
                ?: return@inTransaction DomainError.NotFound("Invoice", invoiceId.toString()).asFailure()
            invoice.refund(reason, now).flatMap { refunded ->
                val saved = invoiceRepository.save(refunded)
                eventPublisher.publish(
                    InvoiceRefundedEvent(
                        invoiceId = saved.id,
                        studentId = saved.studentId,
                        amountMinorUnits = saved.amount.amountMinorUnits,
                        currency = saved.amount.currency,
                        reason = reason.trim(),
                        actor = actor,
                        occurredAt = now,
                    ),
                )
                saved.asSuccess()
            }
        }

    fun listByStudent(studentId: UUID): List<Invoice> = invoiceRepository.findByStudentId(studentId)

    fun listInvoices(
        month: YearMonth?,
        status: InvoiceStatus?,
        studentId: UUID?,
    ): List<Invoice> = invoiceRepository.findByFilters(
        monthStart = month?.atDay(1),
        monthEnd = month?.atEndOfMonth(),
        status = status,
        studentId = studentId,
    )
}
