package com.englishplatform.domain.student

enum class ContractStatus {
    ACTIVE,
    EXHAUSTED,
    EXPIRED,
    CANCELLED;

    fun canTransitionTo(target: ContractStatus): Boolean = when (this) {
        ACTIVE -> target == EXHAUSTED || target == EXPIRED || target == CANCELLED
        EXHAUSTED -> target == ACTIVE || target == EXPIRED || target == CANCELLED
        EXPIRED -> false
        CANCELLED -> false
    }
}
