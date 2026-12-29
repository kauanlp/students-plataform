package com.englishplatform.adapters.web.curriculum

import com.englishplatform.adapters.web.common.toHttpResponse
import com.englishplatform.application.curriculum.ManageHomeworkUseCase
import com.englishplatform.application.curriculum.ManageMaterialUseCase
import com.englishplatform.application.curriculum.ManageStudyTrackUseCase
import com.englishplatform.domain.curriculum.Material
import com.englishplatform.domain.curriculum.MaterialType
import com.englishplatform.domain.curriculum.StudyTrack
import com.englishplatform.domain.student.CefrLevel
import jakarta.validation.Valid
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.GET
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import java.util.UUID

@Path("/api/v1/curriculum")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
class CurriculumResource(
    private val studyTrackUseCase: ManageStudyTrackUseCase,
    private val materialUseCase: ManageMaterialUseCase,
    private val homeworkUseCase: ManageHomeworkUseCase,
) {
    @POST
    @Path("/tracks")
    fun createTrack(@Valid request: CreateStudyTrackRequest): Response =
        studyTrackUseCase.create(request.title, request.cefrLevel, request.description, request.topics)
            .toHttpResponse(Response.Status.CREATED)

    @GET
    @Path("/tracks")
    fun listTracks(@QueryParam("cefrLevel") cefrLevel: CefrLevel?): List<StudyTrack> =
        studyTrackUseCase.list(cefrLevel)

    @POST
    @Path("/materials")
    fun registerMaterial(@Valid request: RegisterMaterialRequest): Response =
        materialUseCase.register(
            title = request.title,
            type = request.type,
            resourceUrl = request.resourceUrl,
            cefrLevel = request.cefrLevel,
            tags = request.tags,
            description = request.description,
        ).toHttpResponse(Response.Status.CREATED)

    @GET
    @Path("/materials")
    fun listMaterials(
        @QueryParam("cefrLevel") cefrLevel: CefrLevel?,
        @QueryParam("type") type: MaterialType?,
    ): List<Material> = materialUseCase.list(cefrLevel, type)

    @POST
    @Path("/assignments")
    fun assignHomework(@Valid request: AssignHomeworkRequest): Response =
        homeworkUseCase.assign(
            studentId = request.studentId,
            lessonSessionId = request.lessonSessionId,
            materialId = request.materialId,
            title = request.title,
            instructions = request.instructions,
            dueAt = request.dueAt,
        ).toHttpResponse(Response.Status.CREATED, CurriculumWebMapper::toResponse)

    @POST
    @Path("/assignments/{id}/submit")
    fun submitHomework(
        @PathParam("id") id: UUID,
        @Valid request: SubmitHomeworkRequest,
    ): Response =
        homeworkUseCase.submit(id, request.submissionNotes)
            .toHttpResponse(Response.Status.OK, CurriculumWebMapper::toResponse)

    @POST
    @Path("/assignments/{id}/review")
    fun reviewHomework(
        @PathParam("id") id: UUID,
        @Valid request: ReviewHomeworkRequest,
    ): Response =
        homeworkUseCase.review(id, request.teacherFeedback)
            .toHttpResponse(Response.Status.OK, CurriculumWebMapper::toResponse)
}
