package com.englishplatform.infrastructure.config

import com.englishplatform.application.billing.AdjustCreditBalanceUseCase
import com.englishplatform.application.billing.GenerateInvoiceUseCase
import com.englishplatform.application.billing.GetMonthlyRevenueReportUseCase
import com.englishplatform.application.billing.ManageInvoiceLifecycleUseCase
import com.englishplatform.application.billing.SettleInvoiceUseCase
import com.englishplatform.domain.billing.CreditLedgerEntry
import com.englishplatform.domain.billing.CreditLedgerRepository
import com.englishplatform.domain.billing.CreditPackageBillingStrategy
import com.englishplatform.domain.billing.IdempotencyRepository
import com.englishplatform.domain.billing.InvoiceFactory
import com.englishplatform.domain.billing.InvoiceRepository
import com.englishplatform.domain.billing.MonthlyFixedBillingStrategy
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.CreditBalanceAdjustedEvent
import com.englishplatform.domain.shared.DomainEvent
import com.englishplatform.domain.shared.DomainEventPublisher
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.student.ContractRepository
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Observes
import jakarta.enterprise.inject.Produces
import java.util.UUID

@ApplicationScoped
class BillingUseCaseProducer {
    @Produces
    @ApplicationScoped
    fun invoiceFactory(): InvoiceFactory = InvoiceFactory(
        strategies = listOf(
            MonthlyFixedBillingStrategy(),
            CreditPackageBillingStrategy(),
        ),
    )

    @Produces
    @ApplicationScoped
    fun generateInvoiceUseCase(
        contractRepository: ContractRepository,
        invoiceRepository: InvoiceRepository,
        invoiceFactory: InvoiceFactory,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
        eventPublisher: DomainEventPublisher,
    ) = GenerateInvoiceUseCase(
        contractRepository = contractRepository,
        invoiceRepository = invoiceRepository,
        invoiceFactory = invoiceFactory,
        clock = clock,
        transactionRunner = transactionRunner,
        eventPublisher = eventPublisher,
    )

    @Produces
    @ApplicationScoped
    fun settleInvoiceUseCase(
        invoiceRepository: InvoiceRepository,
        idempotencyRepository: IdempotencyRepository,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
        eventPublisher: DomainEventPublisher,
    ) = SettleInvoiceUseCase(
        invoiceRepository = invoiceRepository,
        idempotencyRepository = idempotencyRepository,
        clock = clock,
        transactionRunner = transactionRunner,
        eventPublisher = eventPublisher,
    )

    @Produces
    @ApplicationScoped
    fun manageInvoiceLifecycleUseCase(
        invoiceRepository: InvoiceRepository,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
        eventPublisher: DomainEventPublisher,
    ) = ManageInvoiceLifecycleUseCase(
        invoiceRepository = invoiceRepository,
        clock = clock,
        transactionRunner = transactionRunner,
        eventPublisher = eventPublisher,
    )

    @Produces
    @ApplicationScoped
    fun adjustCreditBalanceUseCase(
        contractRepository: ContractRepository,
        clock: ClockPort,
        transactionRunner: TransactionRunner,
        eventPublisher: DomainEventPublisher,
    ) = AdjustCreditBalanceUseCase(
        contractRepository = contractRepository,
        clock = clock,
        transactionRunner = transactionRunner,
        eventPublisher = eventPublisher,
    )

    @Produces
    @ApplicationScoped
    fun getMonthlyRevenueReportUseCase(
        invoiceRepository: InvoiceRepository,
        creditLedgerRepository: CreditLedgerRepository,
        clock: ClockPort,
    ) = GetMonthlyRevenueReportUseCase(invoiceRepository, creditLedgerRepository, clock)
}

@ApplicationScoped
class CreditLedgerEventObserver(
    private val creditLedgerRepository: CreditLedgerRepository,
) {
    fun onDomainEvent(@Observes event: DomainEvent) {
        if (event is CreditBalanceAdjustedEvent) {
            creditLedgerRepository.save(
                CreditLedgerEntry(
                    id = UUID.randomUUID(),
                    contractId = event.contractId,
                    studentId = event.studentId,
                    delta = event.delta,
                    balanceAfter = event.balanceAfter,
                    reason = event.reason,
                    referenceId = null,
                    actor = event.actor,
                    createdAt = event.occurredAt,
                ),
            )
        }
    }
}
