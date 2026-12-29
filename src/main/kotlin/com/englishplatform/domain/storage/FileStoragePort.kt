package com.englishplatform.domain.storage

interface FileStoragePort {
    fun createPresignedUpload(
        objectKey: String,
        contentType: String,
    ): PresignedUploadTicket

    fun createPresignedDownload(
        objectKey: String,
    ): PresignedDownloadTicket
}
