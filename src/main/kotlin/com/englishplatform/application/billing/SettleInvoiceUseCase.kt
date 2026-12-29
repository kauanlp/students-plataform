package com.englishplatform.application.billing

import com.englishplatform.domain.billing.IdempotencyRecord
import com.englishplatform.domain.billing.IdempotencyRepository
import com.englishplatform.domain.billing.Invoice
import com.englishplatform.domain.billing.InvoiceRepository
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainEventPublisher
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.DuplicateWebhookDetectedEvent
import com.englishplatform.domain.shared.InvoicePaidEvent
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import java.util.UUID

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
