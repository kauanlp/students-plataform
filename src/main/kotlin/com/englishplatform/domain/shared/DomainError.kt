package com.englishplatform.domain.shared

sealed interface DomainError {
    val code: String
    val message: String

    data class NotFound(
        val entity: String,
        val identifier: String,
        override val message: String = "$entity not found: $identifier",
    ) : DomainError {
        override val code: String = "NOT_FOUND"
    }

    data class ValidationError(
        val field: String,
        override val message: String,
    ) : DomainError {
        override val code: String = "VALIDATION_ERROR"
    }

    data class Conflict(
        override val message: String,
        override val code: String = "CONFLICT",
    ) : DomainError

    data class InvalidStateTransition(
        val entity: String,
        val fromState: String,
        val toState: String,
        override val message: String = "Invalid $entity transition from $fromState to $toState",
    ) : DomainError {
        override val code: String = "INVALID_STATE_TRANSITION"
    }

    data class InsufficientCredits(
        val studentId: String,
        val required: Int,
        val available: Int,
        override val message: String = "Insufficient credits for student $studentId: required=$required, available=$available",
    ) : DomainError {
        override val code: String = "INSUFFICIENT_CREDITS"
    }

    data class RuleViolation(
        val rule: String,
        override val message: String,
    ) : DomainError {
        override val code: String = "RULE_VIOLATION"
    }

    data class DuplicateOperation(
        val idempotencyKey: String,
        override val message: String = "Operation already processed for idempotency key: $idempotencyKey",
    ) : DomainError {
        override val code: String = "DUPLICATE_OPERATION"
    }
}
