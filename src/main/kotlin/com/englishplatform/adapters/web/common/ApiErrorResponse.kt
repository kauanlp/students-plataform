package com.englishplatform.adapters.web.common

import java.time.Instant

data class ApiErrorResponse(
    val code: String,
    val message: String,
    val details: Map<String, String> = emptyMap(),
    val timestamp: Instant = Instant.now(),
)
