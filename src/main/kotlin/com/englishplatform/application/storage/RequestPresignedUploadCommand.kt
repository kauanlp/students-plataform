package com.englishplatform.application.storage

import com.englishplatform.domain.storage.StorageCategory

data class RequestPresignedUploadCommand(
    val category: StorageCategory,
    val fileName: String,
    val contentType: String,
    val fileSizeBytes: Long,
)
