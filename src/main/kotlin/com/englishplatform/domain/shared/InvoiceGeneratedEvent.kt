package com.englishplatform.domain.shared

import java.time.Instant
import java.util.UUID

data class InvoiceGeneratedEvent(
    val invoiceId: UUID,
    val studentId: UUID,
    val amountMinorUnits: Long,
    val currency: String,
    override val occurredAt: Instant,
) : DomainEvent
