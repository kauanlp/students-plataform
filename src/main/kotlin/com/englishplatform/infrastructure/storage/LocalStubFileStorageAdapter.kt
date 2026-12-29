package com.englishplatform.infrastructure.storage

import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.storage.FileStoragePort
import com.englishplatform.domain.storage.PresignedDownloadTicket
import com.englishplatform.domain.storage.PresignedUploadTicket
import java.time.Duration

class LocalStubFileStorageAdapter(
    private val bucket: String,
    private val presignDurationMinutes: Long,
    private val clock: ClockPort,
) : FileStoragePort {

    override fun createPresignedUpload(
        objectKey: String,
        contentType: String,
    ): PresignedUploadTicket {
        val expiresAt = clock.now().plus(Duration.ofMinutes(presignDurationMinutes))
        val baseUrl = "https://$bucket.s3.local/$objectKey"
        return PresignedUploadTicket(
            objectKey = objectKey,
            uploadUrl = "$baseUrl?X-Amz-Expires=${presignDurationMinutes * 60}",
            resourceUrl = baseUrl,
            contentType = contentType,
            expiresAt = expiresAt,
        )
    }

    override fun createPresignedDownload(objectKey: String): PresignedDownloadTicket {
        val expiresAt = clock.now().plus(Duration.ofMinutes(presignDurationMinutes))
        return PresignedDownloadTicket(
            objectKey = objectKey,
            downloadUrl = "https://$bucket.s3.local/$objectKey?X-Amz-Expires=${presignDurationMinutes * 60}",
            expiresAt = expiresAt,
        )
    }
}
