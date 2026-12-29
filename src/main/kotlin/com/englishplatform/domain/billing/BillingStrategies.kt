package com.englishplatform.domain.billing

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.Money
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.ContractType
import com.englishplatform.domain.student.EnrollmentContract
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

data class BillingCharge(
    val amount: Money,
    val description: String,
    val dueDate: LocalDate,
)

interface BillingCalculationStrategy {
    fun supports(contractType: ContractType): Boolean
    fun calculate(contract: EnrollmentContract, referenceMonth: YearMonth): DomainResult<BillingCharge>
}

class MonthlyFixedBillingStrategy : BillingCalculationStrategy {
    override fun supports(contractType: ContractType): Boolean =
        contractType == ContractType.MONTHLY_FIXED

    override fun calculate(contract: EnrollmentContract, referenceMonth: YearMonth): DomainResult<BillingCharge> {
        val day = contract.billingDayOfMonth ?: 5
        val clampedDay = minOf(day, referenceMonth.lengthOfMonth())
        return BillingCharge(
            amount = contract.price,
            description = "Monthly tuition - $referenceMonth",
            dueDate = referenceMonth.atDay(clampedDay),
        ).asSuccess()
    }
}

class CreditPackageBillingStrategy : BillingCalculationStrategy {
    override fun supports(contractType: ContractType): Boolean =
        contractType == ContractType.CREDIT_PACKAGE

    override fun calculate(contract: EnrollmentContract, referenceMonth: YearMonth): DomainResult<BillingCharge> =
        BillingCharge(
            amount = contract.price,
            description = "Lesson package (${contract.totalCredits} credits)",
            dueDate = referenceMonth.atDay(minOf(10, referenceMonth.lengthOfMonth())),
        ).asSuccess()
}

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
