package com.englishplatform.application.billing

import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.CreditBalanceAdjustedEvent
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainEventPublisher
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.EnrollmentContract
import java.util.UUID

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
