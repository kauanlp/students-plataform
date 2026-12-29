package com.englishplatform.adapters.web.billing

import java.math.BigDecimal

data class MonthlyRevenueResponse(
    val yearMonth: String,
    val currency: String,
    val totalBilled: BigDecimal,
    val totalPaid: BigDecimal,
    val totalPending: BigDecimal,
    val totalOverdue: BigDecimal,
    val totalWaived: BigDecimal,
    val totalRefunded: BigDecimal,
    val overdueCount: Int,
    val delinquencyRatePercent: BigDecimal,
)
