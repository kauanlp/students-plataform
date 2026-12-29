package com.englishplatform.domain.audit

enum class AuditAction {
    OUT_OF_POLICY_RESCHEDULE,
    OUT_OF_POLICY_CANCEL,
    INVOICE_REFUND,
    CREDIT_BALANCE_ADJUSTMENT,
    PAYMENT_CONFIRMED,
    WEBHOOK_DUPLICATE_IGNORED,
}
