package com.englishplatform.domain.shared

import java.time.Instant
import java.util.UUID

data class InvoicePaidEvent(
    val invoiceId: UUID,
    val studentId: UUID,
    val amountMinorUnits: Long,
    val currency: String,
    val idempotencyKey: String?,
    val actor: String,
    override val occurredAt: Instant,
) : DomainEvent
