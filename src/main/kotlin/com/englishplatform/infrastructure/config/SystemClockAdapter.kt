package com.englishplatform.infrastructure.config

import com.englishplatform.domain.shared.ClockPort
import jakarta.enterprise.context.ApplicationScoped
import java.time.Instant

@ApplicationScoped
class SystemClockAdapter : ClockPort {
    override fun now(): Instant = Instant.now()
}
