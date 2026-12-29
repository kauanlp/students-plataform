package com.englishplatform.adapters.web.student

import com.englishplatform.domain.student.ContractStatus
import com.englishplatform.domain.student.ContractType
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class ContractResponse(
    val id: UUID,
    val studentId: UUID,
    val type: ContractType,
    val totalCredits: Int,
    val remainingCredits: Int,
    val priceAmount: BigDecimal,
    val currency: String,
    val billingDayOfMonth: Int?,
    val validFrom: Instant,
    val validUntil: Instant?,
    val status: ContractStatus,
    val createdAt: Instant,
)
