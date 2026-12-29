package com.englishplatform.infrastructure.config

import com.englishplatform.application.storage.RequestPresignedDownloadUseCase
import com.englishplatform.application.storage.RequestPresignedUploadUseCase
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.storage.FileStoragePort
import com.englishplatform.infrastructure.storage.LocalStubFileStorageAdapter
import com.englishplatform.infrastructure.storage.S3FileStorageAdapter
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.inject.Disposes
import jakarta.enterprise.inject.Produces

@ApplicationScoped
class StorageUseCaseProducer {

    @Produces
    @ApplicationScoped
    fun fileStoragePort(
        config: PlatformConfig,
        clock: ClockPort,
    ): FileStoragePort {
        val storage = config.storage()
        return if (storage.provider().equals("LOCAL", ignoreCase = true)) {
            LocalStubFileStorageAdapter(
                bucket = storage.bucket(),
                presignDurationMinutes = storage.presignDurationMinutes(),
                clock = clock,
            )
        } else {
            S3FileStorageAdapter(
                bucket = storage.bucket(),
                region = storage.region(),
                presignDurationMinutes = storage.presignDurationMinutes(),
                clock = clock,
                endpointOverride = storage.endpointOverride().orElse(null),
                publicBaseUrl = storage.publicBaseUrl().orElse(null),
                forcePathStyle = storage.forcePathStyle(),
            )
        }
    }

    fun closeFileStoragePort(@Disposes port: FileStoragePort) {
        if (port is AutoCloseable) {
            port.close()
        }
    }

    @Produces
    @ApplicationScoped
    fun requestPresignedUploadUseCase(
        fileStoragePort: FileStoragePort,
        clock: ClockPort,
        config: PlatformConfig,
    ): RequestPresignedUploadUseCase = RequestPresignedUploadUseCase(
        fileStoragePort = fileStoragePort,
        clock = clock,
        maxFileSizeBytes = config.storage().maxFileSizeMb() * 1024L * 1024L,
    )

    @Produces
    @ApplicationScoped
    fun requestPresignedDownloadUseCase(
        fileStoragePort: FileStoragePort,
    ): RequestPresignedDownloadUseCase = RequestPresignedDownloadUseCase(fileStoragePort)
}
