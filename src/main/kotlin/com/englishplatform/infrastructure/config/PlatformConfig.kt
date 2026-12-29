package com.englishplatform.infrastructure.config

import io.smallrye.config.ConfigMapping
import io.smallrye.config.WithDefault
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
