package com.englishplatform.infrastructure.config

import com.englishplatform.domain.billing.CreditLedgerEntry
import com.englishplatform.domain.billing.CreditLedgerRepository
import com.englishplatform.domain.shared.CreditBalanceAdjustedEvent
import com.englishplatform.domain.shared.DomainEvent
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Observes
import java.util.UUID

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
