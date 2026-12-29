package com.englishplatform.domain.shared

import java.time.Instant
import java.util.UUID

data class CreditBalanceAdjustedEvent(
    val contractId: UUID,
    val studentId: UUID,
    val delta: Int,
    val balanceAfter: Int,
    val reason: String,
    val actor: String,
    override val occurredAt: Instant,
) : DomainEvent
