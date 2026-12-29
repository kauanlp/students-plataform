package com.englishplatform.adapters.web.billing

import com.englishplatform.domain.billing.InvoiceStatus
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class InvoiceResponse(
    val id: UUID,
    val studentId: UUID,
    val contractId: UUID?,
    val description: String,
    val amount: BigDecimal,
    val currency: String,
    val dueDate: LocalDate,
    val status: InvoiceStatus,
    val paymentProofUrl: String?,
    val notes: String?,
    val paidAt: Instant?,
    val idempotencyKey: String?,
)
