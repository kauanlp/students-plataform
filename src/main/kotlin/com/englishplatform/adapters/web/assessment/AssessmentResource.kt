package com.englishplatform.adapters.web.assessment

import com.englishplatform.adapters.web.common.toHttpResponse
import com.englishplatform.application.assessment.GetStudentProgressTimelineUseCase
import com.englishplatform.application.assessment.RecordSkillAssessmentUseCase
import jakarta.validation.Valid
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.GET
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import java.util.UUID

@Path("/api/v1/assessments")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
class AssessmentResource(
    private val recordSkillAssessmentUseCase: RecordSkillAssessmentUseCase,
    private val getStudentProgressTimelineUseCase: GetStudentProgressTimelineUseCase,
) {
    @POST
    fun record(@Valid request: RecordSkillAssessmentRequest): Response =
        recordSkillAssessmentUseCase.execute(
            studentId = request.studentId,
            lessonSessionId = request.lessonSessionId,
            skill = request.skill,
            rawScore = request.score,
            targetCefrLevel = request.targetCefrLevel,
            rubricNotes = request.rubricNotes,
        ).toHttpResponse(Response.Status.CREATED, AssessmentWebMapper::toResponse)

    @GET
    @Path("/students/{studentId}/timeline")
    fun getTimeline(@PathParam("studentId") studentId: UUID): Response =
        getStudentProgressTimelineUseCase.execute(studentId)
            .toHttpResponse(Response.Status.OK, AssessmentWebMapper::toResponse)
}
