package com.englishplatform.domain.billing

import java.time.Instant
import java.util.UUID

data class CreditLedgerEntry(
    val id: UUID,
    val contractId: UUID,
    val studentId: UUID,
    val delta: Int,
    val balanceAfter: Int,
    val reason: String,
    val referenceId: String?,
    val actor: String,
    val createdAt: Instant,
)
