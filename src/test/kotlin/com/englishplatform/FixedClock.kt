package com.englishplatform

import com.englishplatform.domain.shared.ClockPort
import java.time.Instant

class FixedClock(var current: Instant = Instant.parse("2026-06-01T12:00:00Z")) : ClockPort {
    override fun now(): Instant = current
}
