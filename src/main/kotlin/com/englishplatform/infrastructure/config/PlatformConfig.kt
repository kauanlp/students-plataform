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

    fun storage(): StorageConfig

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

    interface StorageConfig {
        @WithDefault("S3")
        fun provider(): String

        @WithDefault("my-english-studio-assets")
        fun bucket(): String

        @WithDefault("us-east-1")
        fun region(): String

        fun endpointOverride(): Optional<String>

        fun publicBaseUrl(): Optional<String>

        @WithDefault("false")
        fun forcePathStyle(): Boolean

        @WithDefault("15")
        fun presignDurationMinutes(): Long

        @WithDefault("25")
        fun maxFileSizeMb(): Long
    }
}
