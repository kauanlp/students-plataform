package com.englishplatform.domain.storage

import com.englishplatform.FixedClock
import com.englishplatform.application.storage.RequestPresignedDownloadUseCase
import com.englishplatform.application.storage.RequestPresignedUploadCommand
import com.englishplatform.application.storage.RequestPresignedUploadUseCase
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.infrastructure.storage.S3FileStorageAdapter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import java.time.Instant

class StoragePresignAndS3AdapterTest {

    private val clock = FixedClock(Instant.parse("2026-06-15T12:00:00Z"))

    private fun buildS3Adapter(publicBaseUrl: String? = null): S3FileStorageAdapter =
        S3FileStorageAdapter(
            bucket = "my-english-studio-assets",
            region = "us-east-1",
            presignDurationMinutes = 15,
            clock = clock,
            publicBaseUrl = publicBaseUrl,
            credentialsProvider = StaticCredentialsProvider.create(
                AwsBasicCredentials.create("AKIAIOSFODNN7EXAMPLE", "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY"),
            ),
        )

    @Test
    fun `S3 adapter generates valid SigV4 presigned upload and download URLs`() {
        buildS3Adapter().use { adapter ->
            val uploadCase = RequestPresignedUploadUseCase(
                fileStoragePort = adapter,
                clock = clock,
                maxFileSizeBytes = 25L * 1024L * 1024L,
            )

            val ticket = uploadCase.execute(
                RequestPresignedUploadCommand(
                    category = StorageCategory.MATERIALS,
                    fileName = "Business Lesson 01 (B2).pdf",
                    contentType = "application/pdf",
                    fileSizeBytes = 512_000L,
                ),
            ).getOrNull()!!

            assertTrue(ticket.objectKey.startsWith("materials/2026-06/"))
            assertTrue(ticket.objectKey.endsWith("Business-Lesson-01-B2-.pdf"))
            assertTrue(ticket.uploadUrl.contains("my-english-studio-assets.s3"))
            assertTrue(ticket.uploadUrl.contains("amazonaws.com"))
            assertTrue(ticket.uploadUrl.contains("X-Amz-Algorithm=AWS4-HMAC-SHA256"))
            assertTrue(ticket.uploadUrl.contains("X-Amz-Signature="))
            assertEquals(ticket.uploadUrl.substringBefore('?'), ticket.resourceUrl)

            val downloadCase = RequestPresignedDownloadUseCase(adapter)
            val download = downloadCase.execute(ticket.objectKey).getOrNull()!!
            assertTrue(download.downloadUrl.contains("X-Amz-Algorithm=AWS4-HMAC-SHA256"))
        }
    }

    @Test
    fun `upload use case rejects disallowed content types and oversized files`() {
        buildS3Adapter(publicBaseUrl = "https://cdn.myenglishstudio.com").use { adapter ->
            val uploadCase = RequestPresignedUploadUseCase(
                fileStoragePort = adapter,
                clock = clock,
                maxFileSizeBytes = 5L * 1024L * 1024L,
            )

            val badType = uploadCase.execute(
                RequestPresignedUploadCommand(
                    category = StorageCategory.MATERIALS,
                    fileName = "script.exe",
                    contentType = "application/x-msdownload",
                    fileSizeBytes = 1024L,
                ),
            )
            assertInstanceOf(DomainError.ValidationError::class.java, badType.errorOrNull())

            val tooLarge = uploadCase.execute(
                RequestPresignedUploadCommand(
                    category = StorageCategory.PAYMENT_PROOFS,
                    fileName = "receipt.pdf",
                    contentType = "application/pdf",
                    fileSizeBytes = 10L * 1024L * 1024L,
                ),
            )
            assertInstanceOf(DomainError.ValidationError::class.java, tooLarge.errorOrNull())

            val downloadCase = RequestPresignedDownloadUseCase(adapter)
            val traversal = downloadCase.execute("../secrets.txt")
            assertInstanceOf(DomainError.ValidationError::class.java, traversal.errorOrNull())
        }
    }
}
