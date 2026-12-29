package com.englishplatform.adapters.web.storage

import java.time.Instant

data class DownloadTicketResponse(
    val objectKey: String,
    val downloadUrl: String,
    val expiresAt: Instant,
)
