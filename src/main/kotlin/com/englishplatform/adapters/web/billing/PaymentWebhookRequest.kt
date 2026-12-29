package com.englishplatform.adapters.web.billing

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import java.util.UUID

data class PaymentWebhookRequest(
    @field:NotBlank val idempotencyKey: String,
    @field:NotBlank val provider: String,
    @field:NotNull val invoiceId: UUID,
    val paymentProofUrl: String? = null,
    val notes: String? = null,
)
