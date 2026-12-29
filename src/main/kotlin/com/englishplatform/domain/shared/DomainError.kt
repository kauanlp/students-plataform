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

sealed interface DomainResult<out T> {
    data class Success<T>(val value: T) : DomainResult<T>
    data class Failure(val error: DomainError) : DomainResult<Nothing>

    val isSuccess: Boolean get() = this is Success
    val isFailure: Boolean get() = this is Failure

    fun getOrNull(): T? = when (this) {
        is Success -> value
        is Failure -> null
    }

    fun errorOrNull(): DomainError? = when (this) {
        is Success -> null
        is Failure -> error
    }
}

inline fun <T, R> DomainResult<T>.map(transform: (T) -> R): DomainResult<R> = when (this) {
    is DomainResult.Success -> DomainResult.Success(transform(value))
    is DomainResult.Failure -> this
}

inline fun <T, R> DomainResult<T>.flatMap(transform: (T) -> DomainResult<R>): DomainResult<R> = when (this) {
    is DomainResult.Success -> transform(value)
    is DomainResult.Failure -> this
}

fun <T> T.asSuccess(): DomainResult<T> = DomainResult.Success(this)

fun DomainError.asFailure(): DomainResult<Nothing> = DomainResult.Failure(this)
