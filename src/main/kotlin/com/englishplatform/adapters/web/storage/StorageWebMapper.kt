package com.englishplatform.adapters.web.storage

import com.englishplatform.domain.storage.PresignedDownloadTicket
import com.englishplatform.domain.storage.PresignedUploadTicket

object StorageWebMapper {
    fun toResponse(ticket: PresignedUploadTicket): UploadTicketResponse = UploadTicketResponse(
        objectKey = ticket.objectKey,
        uploadUrl = ticket.uploadUrl,
        resourceUrl = ticket.resourceUrl,
        contentType = ticket.contentType,
        expiresAt = ticket.expiresAt,
    )

    fun toResponse(ticket: PresignedDownloadTicket): DownloadTicketResponse = DownloadTicketResponse(
        objectKey = ticket.objectKey,
        downloadUrl = ticket.downloadUrl,
        expiresAt = ticket.expiresAt,
    )
}
