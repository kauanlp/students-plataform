package com.englishplatform.domain.billing

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.EnrollmentContract
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

class InvoiceFactory(
    private val strategies: List<BillingCalculationStrategy>,
) {
    fun createForContract(
        contract: EnrollmentContract,
        referenceMonth: YearMonth,
        customDueDate: LocalDate?,
        customDescription: String?,
        now: Instant,
    ): DomainResult<Invoice> {
        val strategy = strategies.firstOrNull { it.supports(contract.type) }
            ?: return DomainError.RuleViolation(
                rule = "UNBILLABLE_CONTRACT_TYPE",
                message = "Contract type ${contract.type} does not generate invoices",
            ).asFailure()

        return strategy.calculate(contract, referenceMonth).flatMap { charge ->
            Invoice(
                id = UUID.randomUUID(),
                studentId = contract.studentId,
                contractId = contract.id,
                description = customDescription?.takeIf { it.isNotBlank() } ?: charge.description,
                amount = charge.amount,
                dueDate = customDueDate ?: charge.dueDate,
                status = InvoiceStatus.PENDING,
                paymentProofUrl = null,
                notes = null,
                paidAt = null,
                idempotencyKey = null,
                createdAt = now,
                updatedAt = now,
            ).asSuccess()
        }
    }
}
