package com.englishplatform.application.storage

import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DateTimeConverter
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.storage.FileStoragePort
import com.englishplatform.domain.storage.PresignedUploadTicket
import java.time.YearMonth
import java.util.UUID

class RequestPresignedUploadUseCase(
    private val fileStoragePort: FileStoragePort,
    private val clock: ClockPort,
    private val maxFileSizeBytes: Long,
) {
    fun execute(command: RequestPresignedUploadCommand): DomainResult<PresignedUploadTicket> {
        val rawName = command.fileName.trim()
        if (rawName.isEmpty()) {
            return DomainError.ValidationError("fileName", "File name cannot be blank").asFailure()
        }
        val normalizedContentType = command.contentType.trim().lowercase()
        if (!isAllowedContentType(normalizedContentType)) {
            return DomainError.ValidationError(
                "contentType",
                "Unsupported content type '$normalizedContentType'. Allowed: PDF, audio, image, video, or plain text",
            ).asFailure()
        }
        if (command.fileSizeBytes <= 0L || command.fileSizeBytes > maxFileSizeBytes) {
            val maxMb = maxFileSizeBytes / (1024L * 1024L)
            return DomainError.ValidationError(
                "fileSizeBytes",
                "File size must be positive and at most ${maxMb}MB",
            ).asFailure()
        }

        val safeFileName = sanitizeFileName(rawName)
        val ym = YearMonth.from(DateTimeConverter.utcDate(clock.now()))
        val objectKey = "${command.category.folderPrefix}/$ym/${UUID.randomUUID()}-$safeFileName"
        return fileStoragePort.createPresignedUpload(objectKey, normalizedContentType).asSuccess()
    }

    private fun isAllowedContentType(contentType: String): Boolean =
        contentType == "application/pdf" ||
            contentType == "text/plain" ||
            contentType.startsWith("audio/") ||
            contentType.startsWith("image/") ||
            contentType.startsWith("video/")

    private fun sanitizeFileName(fileName: String): String {
        val baseName = fileName.substringAfterLast('/').substringAfterLast('\\')
        val cleaned = baseName.replace(UNSAFE_CHARS_REGEX, "-").trim('-')
        return cleaned.ifEmpty { "file" }.take(100)
    }

    companion object {
        private val UNSAFE_CHARS_REGEX = Regex("[^A-Za-z0-9._-]+")
    }
}
