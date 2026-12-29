package com.englishplatform.domain.shared

import java.time.Instant
import java.util.UUID

data class DuplicateWebhookDetectedEvent(
    val idempotencyKey: String,
    val provider: String,
    val invoiceId: UUID?,
    override val occurredAt: Instant,
) : DomainEvent
