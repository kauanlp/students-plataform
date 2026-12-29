package com.englishplatform.application.billing

import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

data class GenerateInvoiceCommand(
    val contractId: UUID,
    val referenceMonth: YearMonth,
    val customDueDate: LocalDate? = null,
    val customDescription: String? = null,
)
