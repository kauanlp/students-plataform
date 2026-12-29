package com.englishplatform.adapters.web.billing

data class PaymentWebhookResponse(
    val invoice: InvoiceResponse,
    val duplicateIgnored: Boolean,
)
