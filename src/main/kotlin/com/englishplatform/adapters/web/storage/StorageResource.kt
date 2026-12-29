package com.englishplatform.adapters.web.storage

import com.englishplatform.adapters.web.common.toHttpResponse
import com.englishplatform.application.storage.RequestPresignedDownloadUseCase
import com.englishplatform.application.storage.RequestPresignedUploadCommand
import com.englishplatform.application.storage.RequestPresignedUploadUseCase
import jakarta.validation.Valid
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.GET
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response

@Path("/api/v1/storage")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
class StorageResource(
    private val requestPresignedUploadUseCase: RequestPresignedUploadUseCase,
    private val requestPresignedDownloadUseCase: RequestPresignedDownloadUseCase,
) {
    @POST
    @Path("/presigned-upload")
    fun createPresignedUpload(@Valid request: CreateUploadTicketRequest): Response =
        requestPresignedUploadUseCase.execute(
            RequestPresignedUploadCommand(
                category = request.category,
                fileName = request.fileName,
                contentType = request.contentType,
                fileSizeBytes = request.fileSizeBytes,
            ),
        ).toHttpResponse(Response.Status.CREATED, StorageWebMapper::toResponse)

    @GET
    @Path("/presigned-download")
    fun createPresignedDownload(@QueryParam("objectKey") objectKey: String?): Response =
        requestPresignedDownloadUseCase.execute(objectKey ?: "")
            .toHttpResponse(Response.Status.OK, StorageWebMapper::toResponse)
}
