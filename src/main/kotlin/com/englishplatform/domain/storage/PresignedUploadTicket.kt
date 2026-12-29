package com.englishplatform.domain.storage

import java.time.Instant

data class PresignedUploadTicket(
    val objectKey: String,
    val uploadUrl: String,
    val resourceUrl: String,
    val contentType: String,
    val expiresAt: Instant,
)
