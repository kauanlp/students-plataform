package com.englishplatform.adapters.web.storage

import com.englishplatform.domain.storage.StorageCategory
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull

data class CreateUploadTicketRequest(
    @field:NotNull val category: StorageCategory,
    @field:NotBlank val fileName: String,
    @field:NotBlank val contentType: String,
    @field:Min(1) val fileSizeBytes: Long,
)
