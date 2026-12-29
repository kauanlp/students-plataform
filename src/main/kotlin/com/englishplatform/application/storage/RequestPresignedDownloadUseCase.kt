package com.englishplatform.application.storage

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.storage.FileStoragePort
import com.englishplatform.domain.storage.PresignedDownloadTicket

class RequestPresignedDownloadUseCase(
    private val fileStoragePort: FileStoragePort,
) {
    fun execute(objectKey: String): DomainResult<PresignedDownloadTicket> {
        val cleanKey = objectKey.trim().trimStart('/')
        if (cleanKey.isEmpty() || cleanKey.contains("..")) {
            return DomainError.ValidationError("objectKey", "Invalid S3 object key").asFailure()
        }
        return fileStoragePort.createPresignedDownload(cleanKey).asSuccess()
    }
}
