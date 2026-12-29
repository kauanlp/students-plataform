package com.englishplatform.adapters.web.billing

data class PayInvoiceRequest(
    val paymentProofUrl: String? = null,
    val notes: String? = null,
)
