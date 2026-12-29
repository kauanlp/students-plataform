package com.englishplatform.domain.shared

import java.time.Instant

interface ClockPort {
    fun now(): Instant
}
