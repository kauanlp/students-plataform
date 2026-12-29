package com.englishplatform

import com.englishplatform.domain.shared.DomainEvent
import com.englishplatform.domain.shared.DomainEventPublisher

class RecordingEventPublisher : DomainEventPublisher {
    val events = mutableListOf<DomainEvent>()
    override fun publish(event: DomainEvent) {
        events += event
    }
}
