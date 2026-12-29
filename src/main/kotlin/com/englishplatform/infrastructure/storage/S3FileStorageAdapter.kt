package com.englishplatform.infrastructure.storage

import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.storage.FileStoragePort
import com.englishplatform.domain.storage.PresignedDownloadTicket
import com.englishplatform.domain.storage.PresignedUploadTicket
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Configuration
import software.amazon.awssdk.services.s3.model.GetObjectRequest
import software.amazon.awssdk.services.s3.model.PutObjectRequest
import software.amazon.awssdk.services.s3.presigner.S3Presigner
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest
import java.net.URI
import java.time.Duration

class S3FileStorageAdapter(
    private val bucket: String,
    private val region: String,
    private val presignDurationMinutes: Long,
    private val clock: ClockPort,
    private val endpointOverride: String? = null,
    private val publicBaseUrl: String? = null,
    private val forcePathStyle: Boolean = false,
    credentialsProvider: AwsCredentialsProvider = DefaultCredentialsProvider.create(),
) : FileStoragePort, AutoCloseable {

    private val presigner: S3Presigner = S3Presigner.builder()
        .region(Region.of(region))
        .credentialsProvider(credentialsProvider)
        .serviceConfiguration(
            S3Configuration.builder()
                .pathStyleAccessEnabled(forcePathStyle)
                .build(),
        )
        .apply {
            val cleanEndpoint = endpointOverride?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanEndpoint != null) {
                endpointOverride(URI.create(cleanEndpoint))
            }
        }
        .build()

    override fun createPresignedUpload(
        objectKey: String,
        contentType: String,
    ): PresignedUploadTicket {
        val signatureDuration = Duration.ofMinutes(presignDurationMinutes)
        val putRequest = PutObjectRequest.builder()
            .bucket(bucket)
            .key(objectKey)
            .contentType(contentType)
            .build()
        val presigned = presigner.presignPutObject(
            PutObjectPresignRequest.builder()
                .signatureDuration(signatureDuration)
                .putObjectRequest(putRequest)
                .build(),
        )
        return PresignedUploadTicket(
            objectKey = objectKey,
            uploadUrl = presigned.url().toString(),
            resourceUrl = buildResourceUrl(objectKey, presigned.url().toString()),
            contentType = contentType,
            expiresAt = clock.now().plus(signatureDuration),
        )
    }

    override fun createPresignedDownload(objectKey: String): PresignedDownloadTicket {
        val signatureDuration = Duration.ofMinutes(presignDurationMinutes)
        val getRequest = GetObjectRequest.builder()
            .bucket(bucket)
            .key(objectKey)
            .build()
        val presigned = presigner.presignGetObject(
            GetObjectPresignRequest.builder()
                .signatureDuration(signatureDuration)
                .getObjectRequest(getRequest)
                .build(),
        )
        return PresignedDownloadTicket(
            objectKey = objectKey,
            downloadUrl = presigned.url().toString(),
            expiresAt = clock.now().plus(signatureDuration),
        )
    }

    private fun buildResourceUrl(objectKey: String, presignedUrl: String): String {
        val customBase = publicBaseUrl?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() }
        if (customBase != null) {
            return "$customBase/$objectKey"
        }
        return presignedUrl.substringBefore('?')
    }

    override fun close() {
        presigner.close()
    }
}
