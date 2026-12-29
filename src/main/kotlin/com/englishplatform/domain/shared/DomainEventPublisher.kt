package com.englishplatform.domain.shared

interface DomainEventPublisher {
    fun publish(event: DomainEvent)
}
