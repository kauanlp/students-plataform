package com.englishplatform.domain.student

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.Money
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import java.time.Instant
import java.util.UUID

data class EnrollmentContract(
    val id: UUID,
    val studentId: UUID,
    val type: ContractType,
    val totalCredits: Int,
    val remainingCredits: Int,
    val price: Money,
    val billingDayOfMonth: Int?,
    val validFrom: Instant,
    val validUntil: Instant?,
    val status: ContractStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long = 0L,
) {
    fun isWithinValidity(at: Instant): Boolean =
        !at.isBefore(validFrom) && (validUntil == null || !at.isAfter(validUntil))

    fun hasCreditTracking(): Boolean = type != ContractType.MONTHLY_FIXED

    fun canScheduleAt(at: Instant, creditsNeeded: Int = 1): Boolean {
        if (status != ContractStatus.ACTIVE) return false
        if (!isWithinValidity(at)) return false
        return !hasCreditTracking() || remainingCredits >= creditsNeeded
    }

    fun consumeCredits(quantity: Int, now: Instant): DomainResult<EnrollmentContract> {
        if (quantity <= 0) {
            return DomainError.ValidationError("quantity", "Credit consumption quantity must be positive").asFailure()
        }
        if (status != ContractStatus.ACTIVE) {
            return DomainError.InvalidStateTransition(
                entity = "EnrollmentContract",
                fromState = status.name,
                toState = "CONSUME_CREDIT",
            ).asFailure()
        }
        if (!isWithinValidity(now)) {
            return DomainError.RuleViolation(
                rule = "CONTRACT_EXPIRED",
                message = "Contract $id is outside its validity period",
            ).asFailure()
        }
        if (!hasCreditTracking()) {
            return asSuccess()
        }
        if (remainingCredits < quantity) {
            return DomainError.InsufficientCredits(
                studentId = studentId.toString(),
                required = quantity,
                available = remainingCredits,
            ).asFailure()
        }
        val nextRemaining = remainingCredits - quantity
        val nextStatus = if (nextRemaining == 0) ContractStatus.EXHAUSTED else ContractStatus.ACTIVE
        return copy(
            remainingCredits = nextRemaining,
            status = nextStatus,
            updatedAt = now,
        ).asSuccess()
    }

    fun adjustCredits(delta: Int, now: Instant): DomainResult<EnrollmentContract> {
        if (!hasCreditTracking()) {
            return DomainError.RuleViolation(
                rule = "NON_CREDIT_CONTRACT",
                message = "Monthly fixed contract $id does not track per-lesson credits",
            ).asFailure()
        }
        if (status == ContractStatus.CANCELLED || status == ContractStatus.EXPIRED) {
            return DomainError.InvalidStateTransition(
                entity = "EnrollmentContract",
                fromState = status.name,
                toState = "ADJUST_CREDITS",
            ).asFailure()
        }
        val nextRemaining = remainingCredits + delta
        if (nextRemaining < 0) {
            return DomainError.InsufficientCredits(
                studentId = studentId.toString(),
                required = -delta,
                available = remainingCredits,
            ).asFailure()
        }
        val nextStatus = when {
            !isWithinValidity(now) -> ContractStatus.EXPIRED
            nextRemaining == 0 -> ContractStatus.EXHAUSTED
            else -> ContractStatus.ACTIVE
        }
        val nextTotal = if (delta > 0 && nextRemaining > totalCredits) nextRemaining else totalCredits
        return copy(
            totalCredits = nextTotal,
            remainingCredits = nextRemaining,
            status = nextStatus,
            updatedAt = now,
        ).asSuccess()
    }

    fun cancel(now: Instant): DomainResult<EnrollmentContract> {
        if (!status.canTransitionTo(ContractStatus.CANCELLED)) {
            return DomainError.InvalidStateTransition(
                entity = "EnrollmentContract",
                fromState = status.name,
                toState = ContractStatus.CANCELLED.name,
            ).asFailure()
        }
        return copy(status = ContractStatus.CANCELLED, updatedAt = now).asSuccess()
    }
}
