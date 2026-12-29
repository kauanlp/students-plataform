package com.englishplatform.application.billing

import java.util.UUID

data class PayInvoiceCommand(
    val invoiceId: UUID,
    val paymentProofUrl: String? = null,
    val notes: String? = null,
    val idempotencyKey: String? = null,
    val actor: String = "teacher",
)
