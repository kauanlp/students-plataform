package com.englishplatform.domain.billing

enum class InvoiceStatus {
    PENDING,
    PAID,
    OVERDUE,
    WAIVED,
    REFUNDED;

    fun canTransitionTo(target: InvoiceStatus): Boolean = when (this) {
        PENDING -> target in setOf(PAID, OVERDUE, WAIVED)
        OVERDUE -> target in setOf(PAID, WAIVED)
        PAID -> target == REFUNDED
        WAIVED, REFUNDED -> false
    }
}
