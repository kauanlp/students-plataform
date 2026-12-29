package com.englishplatform.domain.storage

import java.time.Instant

data class PresignedDownloadTicket(
    val objectKey: String,
    val downloadUrl: String,
    val expiresAt: Instant,
)
