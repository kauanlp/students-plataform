package com.englishplatform.domain.student

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.Money
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import java.time.Instant
import java.util.UUID

sealed interface ContractCreationSpec {
    val studentId: UUID
    val validFrom: Instant

    data class MonthlyFixed(
        override val studentId: UUID,
        val monthlyFee: Money,
        val billingDayOfMonth: Int,
        override val validFrom: Instant,
        val validUntil: Instant? = null,
    ) : ContractCreationSpec

    data class CreditPackage(
        override val studentId: UUID,
        val totalCredits: Int,
        val packagePrice: Money,
        override val validFrom: Instant,
        val validUntil: Instant? = null,
    ) : ContractCreationSpec

    data class MakeupCredit(
        override val studentId: UUID,
        val credits: Int,
        override val validFrom: Instant,
        val validUntil: Instant,
        val currency: String = Money.DEFAULT_CURRENCY,
    ) : ContractCreationSpec
}

object ContractFactory {
    fun create(spec: ContractCreationSpec, now: Instant): DomainResult<EnrollmentContract> = when (spec) {
        is ContractCreationSpec.MonthlyFixed -> {
            when {
                !spec.monthlyFee.isPositive() ->
                    DomainError.ValidationError("monthlyFee", "Monthly fee must be positive").asFailure()
                spec.billingDayOfMonth !in 1..28 ->
                    DomainError.ValidationError("billingDayOfMonth", "Billing day must be between 1 and 28").asFailure()
                spec.validUntil != null && !spec.validUntil.isAfter(spec.validFrom) ->
                    DomainError.ValidationError("validUntil", "validUntil must be after validFrom").asFailure()
                else -> EnrollmentContract(
                    id = UUID.randomUUID(),
                    studentId = spec.studentId,
                    type = ContractType.MONTHLY_FIXED,
                    totalCredits = 0,
                    remainingCredits = 0,
                    price = spec.monthlyFee,
                    billingDayOfMonth = spec.billingDayOfMonth,
                    validFrom = spec.validFrom,
                    validUntil = spec.validUntil,
                    status = ContractStatus.ACTIVE,
                    createdAt = now,
                    updatedAt = now,
                ).asSuccess()
            }
        }

        is ContractCreationSpec.CreditPackage -> {
            when {
                spec.totalCredits <= 0 ->
                    DomainError.ValidationError("totalCredits", "Credit package must include at least 1 credit").asFailure()
                !spec.packagePrice.isPositive() ->
                    DomainError.ValidationError("packagePrice", "Package price must be positive").asFailure()
                spec.validUntil != null && !spec.validUntil.isAfter(spec.validFrom) ->
                    DomainError.ValidationError("validUntil", "validUntil must be after validFrom").asFailure()
                else -> EnrollmentContract(
                    id = UUID.randomUUID(),
                    studentId = spec.studentId,
                    type = ContractType.CREDIT_PACKAGE,
                    totalCredits = spec.totalCredits,
                    remainingCredits = spec.totalCredits,
                    price = spec.packagePrice,
                    billingDayOfMonth = null,
                    validFrom = spec.validFrom,
                    validUntil = spec.validUntil,
                    status = ContractStatus.ACTIVE,
                    createdAt = now,
                    updatedAt = now,
                ).asSuccess()
            }
        }

        is ContractCreationSpec.MakeupCredit -> {
            when {
                spec.credits <= 0 ->
                    DomainError.ValidationError("credits", "Makeup credits must be positive").asFailure()
                !spec.validUntil.isAfter(spec.validFrom) ->
                    DomainError.ValidationError("validUntil", "Makeup credit expiry must be after validFrom").asFailure()
                else -> EnrollmentContract(
                    id = UUID.randomUUID(),
                    studentId = spec.studentId,
                    type = ContractType.MAKEUP_CREDIT,
                    totalCredits = spec.credits,
                    remainingCredits = spec.credits,
                    price = Money.zero(spec.currency),
                    billingDayOfMonth = null,
                    validFrom = spec.validFrom,
                    validUntil = spec.validUntil,
                    status = ContractStatus.ACTIVE,
                    createdAt = now,
                    updatedAt = now,
                ).asSuccess()
            }
        }
    }
}
