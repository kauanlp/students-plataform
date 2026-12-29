package com.englishplatform.adapters.web.billing

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import java.time.LocalDate
import java.util.UUID

data class GenerateInvoiceRequest(
    @field:NotNull val contractId: UUID,
    @field:NotBlank val referenceMonth: String,
    val customDueDate: LocalDate? = null,
    val customDescription: String? = null,
)
