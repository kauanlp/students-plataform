package com.englishplatform.application.billing

import java.util.UUID

data class PaymentWebhookCommand(
    val idempotencyKey: String,
    val provider: String,
    val invoiceId: UUID,
    val paymentProofUrl: String? = null,
    val notes: String? = null,
)
