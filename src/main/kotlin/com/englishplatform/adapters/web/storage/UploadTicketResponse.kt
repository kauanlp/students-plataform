package com.englishplatform.adapters.web.storage

import java.time.Instant

data class UploadTicketResponse(
    val objectKey: String,
    val uploadUrl: String,
    val resourceUrl: String,
    val contentType: String,
    val expiresAt: Instant,
)
