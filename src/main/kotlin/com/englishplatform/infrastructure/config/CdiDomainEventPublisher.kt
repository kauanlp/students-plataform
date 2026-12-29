package com.englishplatform.infrastructure.config

import com.englishplatform.domain.shared.DomainEvent
import com.englishplatform.domain.shared.DomainEventPublisher
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Event

@ApplicationScoped
class CdiDomainEventPublisher(
    private val eventBus: Event<DomainEvent>,
) : DomainEventPublisher {
    override fun publish(event: DomainEvent) {
        eventBus.fire(event)
    }
}
