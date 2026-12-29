package com.englishplatform.application.billing

import com.englishplatform.domain.billing.Invoice
import com.englishplatform.domain.billing.InvoiceFactory
import com.englishplatform.domain.billing.InvoiceRepository
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainEventPublisher
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.InvoiceGeneratedEvent
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.EnrollmentContract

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
