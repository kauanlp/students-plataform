package com.englishplatform.adapters.web.student

import com.englishplatform.adapters.web.common.toHttpResponse
import com.englishplatform.application.student.ManageClassGroupUseCase
import jakarta.validation.Valid
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import java.util.UUID

@Path("/api/v1/class-groups")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
class ClassGroupResource(
    private val manageClassGroupUseCase: ManageClassGroupUseCase,
) {
    @POST
    fun create(@Valid request: CreateClassGroupRequest): Response =
        manageClassGroupUseCase.createGroup(
            name = request.name,
            cefrLevel = request.cefrLevel,
            channel = request.channel,
            maxStudents = request.maxStudents,
            initialStudentIds = request.initialStudentIds,
        ).toHttpResponse(Response.Status.CREATED, StudentWebMapper::toResponse)

    @POST
    @Path("/{id}/members")
    fun addMember(
        @PathParam("id") id: UUID,
        @Valid request: AddGroupMemberRequest,
    ): Response =
        manageClassGroupUseCase.addStudentToGroup(id, request.studentId)
            .toHttpResponse(Response.Status.OK, StudentWebMapper::toResponse)
}
