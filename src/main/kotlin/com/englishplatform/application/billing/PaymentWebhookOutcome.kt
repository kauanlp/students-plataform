package com.englishplatform.application.billing

import com.englishplatform.domain.billing.Invoice

data class PaymentWebhookOutcome(
    val invoice: Invoice,
    val duplicateIgnored: Boolean,
)
