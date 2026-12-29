package com.englishplatform.application.billing

import com.englishplatform.domain.billing.CreditLedgerEntry
import com.englishplatform.domain.billing.CreditLedgerRepository
import com.englishplatform.domain.billing.IdempotencyRecord
import com.englishplatform.domain.billing.IdempotencyRepository
import com.englishplatform.domain.billing.Invoice
import com.englishplatform.domain.billing.InvoiceFactory
import com.englishplatform.domain.billing.InvoiceRepository
import com.englishplatform.domain.billing.MonthlyRevenueSummary
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.CreditBalanceAdjustedEvent
import com.englishplatform.domain.shared.DateTimeConverter
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainEventPublisher
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.DuplicateWebhookDetectedEvent
import com.englishplatform.domain.shared.InvoiceGeneratedEvent
import com.englishplatform.domain.shared.InvoicePaidEvent
import com.englishplatform.domain.shared.InvoiceRefundedEvent
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.EnrollmentContract
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

data class GenerateInvoiceCommand(
    val contractId: UUID,
    val referenceMonth: YearMonth,
    val customDueDate: LocalDate? = null,
    val customDescription: String? = null,
)

data class PayInvoiceCommand(
    val invoiceId: UUID,
    val paymentProofUrl: String? = null,
    val notes: String? = null,
    val idempotencyKey: String? = null,
    val actor: String = "teacher",
)

data class PaymentWebhookCommand(
    val idempotencyKey: String,
    val provider: String,
    val invoiceId: UUID,
    val paymentProofUrl: String? = null,
    val notes: String? = null,
)

data class PaymentWebhookOutcome(
    val invoice: Invoice,
    val duplicateIgnored: Boolean,
)

class GenerateInvoiceUseCase(
    private val contractRepository: ContractRepository,
    private val invoiceRepository: InvoiceRepository,
    private val invoiceFactory: InvoiceFactory,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
    private val eventPublisher: DomainEventPublisher,
) {
    fun execute(command: GenerateInvoiceCommand): DomainResult<Invoice> =
        transactionRunner.inTransaction {
            val now = clock.now()
            val contract = contractRepository.findById(command.contractId)
                ?: return@inTransaction DomainError.NotFound("EnrollmentContract", command.contractId.toString()).asFailure()
            invoiceFactory.createForContract(
                contract = contract,
                referenceMonth = command.referenceMonth,
                customDueDate = command.customDueDate,
                customDescription = command.customDescription,
                now = now,
            ).flatMap { invoice ->
                val saved = invoiceRepository.save(invoice)
                eventPublisher.publish(
                    InvoiceGeneratedEvent(
                        invoiceId = saved.id,
                        studentId = saved.studentId,
                        amountMinorUnits = saved.amount.amountMinorUnits,
                        currency = saved.amount.currency,
                        occurredAt = now,
                    ),
                )
                saved.asSuccess()
            }
        }
}

class SettleInvoiceUseCase(
    private val invoiceRepository: InvoiceRepository,
    private val idempotencyRepository: IdempotencyRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
    private val eventPublisher: DomainEventPublisher,
) {
    fun payManually(command: PayInvoiceCommand): DomainResult<Invoice> =
        settle(
            invoiceId = command.invoiceId,
            paymentProofUrl = command.paymentProofUrl,
            notes = command.notes,
            idempotencyKey = command.idempotencyKey?.trim()?.takeIf { it.isNotEmpty() },
            operationType = "MANUAL_PAYMENT",
            provider = "manual",
            actor = command.actor,
        ).flatMap { it.invoice.asSuccess() }

    fun processWebhook(command: PaymentWebhookCommand): DomainResult<PaymentWebhookOutcome> {
        if (command.idempotencyKey.isBlank()) {
            return DomainError.ValidationError("idempotencyKey", "Webhook idempotency key is mandatory").asFailure()
        }
        return settle(
            invoiceId = command.invoiceId,
            paymentProofUrl = command.paymentProofUrl,
            notes = command.notes ?: "Settled via ${command.provider} webhook",
            idempotencyKey = command.idempotencyKey.trim(),
            operationType = "PAYMENT_WEBHOOK:${command.provider.uppercase()}",
            provider = command.provider,
            actor = "webhook:${command.provider}",
        )
    }

    private fun settle(
        invoiceId: UUID,
        paymentProofUrl: String?,
        notes: String?,
        idempotencyKey: String?,
        operationType: String,
        provider: String,
        actor: String,
    ): DomainResult<PaymentWebhookOutcome> = transactionRunner.inTransaction {
        val now = clock.now()
        if (idempotencyKey != null) {
            val existing = idempotencyRepository.findByKey(idempotencyKey)
            if (existing != null) {
                val existingInvoice = invoiceRepository.findById(existing.resourceId)
                    ?: return@inTransaction DomainError.NotFound("Invoice", existing.resourceId.toString()).asFailure()
                eventPublisher.publish(
                    DuplicateWebhookDetectedEvent(
                        idempotencyKey = idempotencyKey,
                        provider = provider,
                        invoiceId = existingInvoice.id,
                        occurredAt = now,
                    ),
                )
                return@inTransaction PaymentWebhookOutcome(
                    invoice = existingInvoice,
                    duplicateIgnored = true,
                ).asSuccess()
            }
        }

        val invoice = invoiceRepository.findById(invoiceId)
            ?: return@inTransaction DomainError.NotFound("Invoice", invoiceId.toString()).asFailure()

        invoice.markPaid(
            paymentProofUrl = paymentProofUrl,
            notes = notes,
            idempotencyKey = idempotencyKey,
            now = now,
        ).flatMap { paid ->
            if (idempotencyKey != null) {
                val acquired = idempotencyRepository.tryAcquire(
                    IdempotencyRecord(
                        idempotencyKey = idempotencyKey,
                        operationType = operationType,
                        resourceId = invoiceId,
                        createdAt = now,
                    ),
                )
                if (!acquired) {
                    val reloaded = invoiceRepository.findById(invoiceId) ?: invoice
                    eventPublisher.publish(
                        DuplicateWebhookDetectedEvent(
                            idempotencyKey = idempotencyKey,
                            provider = provider,
                            invoiceId = reloaded.id,
                            occurredAt = now,
                        ),
                    )
                    return@flatMap PaymentWebhookOutcome(
                        invoice = reloaded,
                        duplicateIgnored = true,
                    ).asSuccess()
                }
            }
            val saved = invoiceRepository.save(paid)
            eventPublisher.publish(
                InvoicePaidEvent(
                    invoiceId = saved.id,
                    studentId = saved.studentId,
                    amountMinorUnits = saved.amount.amountMinorUnits,
                    currency = saved.amount.currency,
                    idempotencyKey = idempotencyKey,
                    actor = actor,
                    occurredAt = now,
                ),
            )
            PaymentWebhookOutcome(invoice = saved, duplicateIgnored = false).asSuccess()
        }
    }
}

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
}

class AdjustCreditBalanceUseCase(
    private val contractRepository: ContractRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
    private val eventPublisher: DomainEventPublisher,
) {
    fun execute(
        contractId: UUID,
        delta: Int,
        reason: String,
        actor: String,
    ): DomainResult<EnrollmentContract> {
        if (delta == 0) {
            return DomainError.ValidationError("delta", "Credit adjustment delta must be non-zero").asFailure()
        }
        if (reason.isBlank()) {
            return DomainError.ValidationError("reason", "Reason is mandatory for manual credit adjustments").asFailure()
        }
        return transactionRunner.inTransaction {
            val now = clock.now()
            val contract = contractRepository.findById(contractId)
                ?: return@inTransaction DomainError.NotFound("EnrollmentContract", contractId.toString()).asFailure()
            contract.adjustCredits(delta, now).flatMap { updated ->
                val saved = contractRepository.save(updated)
                eventPublisher.publish(
                    CreditBalanceAdjustedEvent(
                        contractId = saved.id,
                        studentId = saved.studentId,
                        delta = delta,
                        balanceAfter = saved.remainingCredits,
                        reason = reason.trim(),
                        actor = actor,
                        occurredAt = now,
                    ),
                )
                saved.asSuccess()
            }
        }
    }
}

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
