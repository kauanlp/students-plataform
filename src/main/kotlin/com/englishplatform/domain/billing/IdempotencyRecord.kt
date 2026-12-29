package com.englishplatform.domain.billing

import java.time.Instant
import java.util.UUID

data class IdempotencyRecord(
    val idempotencyKey: String,
    val operationType: String,
    val resourceId: UUID,
    val createdAt: Instant,
)
