package com.englishplatform.infrastructure.config

import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainEvent
import com.englishplatform.domain.shared.DomainEventPublisher
import com.englishplatform.domain.shared.TransactionRunner
import io.smallrye.config.ConfigMapping
import io.smallrye.config.WithDefault
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Event
import jakarta.transaction.Transactional
import java.time.Instant
import java.util.Optional

@ConfigMapping(prefix = "englishplatform")
interface PlatformConfig {
    @WithDefault("America/Sao_Paulo")
    fun teacherTimezone(): String

    @WithDefault("BRL")
    fun defaultCurrency(): String

    fun scheduling(): SchedulingConfig

    fun notifications(): NotificationConfig

    interface SchedulingConfig {
        @WithDefault("24")
        fun cancellationNoticeHours(): Long

        @WithDefault("2")
        fun minimumAdvanceHours(): Long

        @WithDefault("30")
        fun makeupExpiryDays(): Long

        @WithDefault("STANDARD")
        fun cancellationPolicy(): String
    }

    interface NotificationConfig {
        @WithDefault("true")
        fun emailEnabled(): Boolean

        @WithDefault("false")
        fun whatsappEnabled(): Boolean

        @WithDefault("false")
        fun webhookEnabled(): Boolean

        fun webhookUrl(): Optional<String>
    }
}

@ApplicationScoped
class SystemClockAdapter : ClockPort {
    override fun now(): Instant = Instant.now()
}

@ApplicationScoped
class QuarkusTransactionRunner : TransactionRunner {
    @Transactional
    override fun <T> inTransaction(block: () -> T): T = block()
}

@ApplicationScoped
class CdiDomainEventPublisher(
    private val eventBus: Event<DomainEvent>,
) : DomainEventPublisher {
    override fun publish(event: DomainEvent) {
        eventBus.fire(event)
    }
}
