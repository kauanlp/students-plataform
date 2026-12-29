package com.englishplatform.domain.shared

import java.time.Instant

sealed interface DomainEvent {
    val occurredAt: Instant
}
