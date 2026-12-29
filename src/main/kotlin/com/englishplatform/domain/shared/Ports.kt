package com.englishplatform.domain.shared

import java.time.Instant

interface ClockPort {
    fun now(): Instant
}

interface TransactionRunner {
    fun <T> inTransaction(block: () -> T): T
}

interface DomainEventPublisher {
    fun publish(event: DomainEvent)
}
