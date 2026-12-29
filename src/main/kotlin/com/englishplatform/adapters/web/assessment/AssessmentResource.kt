package com.englishplatform.adapters.web.assessment

import com.englishplatform.adapters.web.common.toHttpResponse
import com.englishplatform.application.assessment.GetStudentProgressTimelineUseCase
import com.englishplatform.application.assessment.RecordSkillAssessmentUseCase
import com.englishplatform.domain.assessment.LanguageSkill
import com.englishplatform.domain.assessment.SkillAssessment
import com.englishplatform.domain.assessment.SkillProgressSummary
import com.englishplatform.domain.assessment.StudentProgressTimeline
import com.englishplatform.domain.student.CefrLevel
import jakarta.validation.Valid
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotNull
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.GET
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class RecordSkillAssessmentRequest(
    @field:NotNull val studentId: UUID,
    val lessonSessionId: UUID? = null,
    @field:NotNull val skill: LanguageSkill,
    @field:NotNull @field:DecimalMin("0.0") @field:DecimalMax("10.0") val score: BigDecimal,
    val targetCefrLevel: CefrLevel? = null,
    val rubricNotes: String = "",
)

data class SkillAssessmentResponse(
    val id: UUID,
    val studentId: UUID,
    val lessonSessionId: UUID?,
    val skill: LanguageSkill,
    val score: BigDecimal,
    val targetCefrLevel: CefrLevel,
    val rubricNotes: String,
    val assessedAt: Instant,
)

data class StudentProgressTimelineResponse(
    val studentId: UUID,
    val currentCefrLevel: CefrLevel,
    val skillSummaries: List<SkillProgressSummary>,
    val entries: List<SkillAssessmentResponse>,
)

object AssessmentWebMapper {
    fun toResponse(assessment: SkillAssessment): SkillAssessmentResponse = SkillAssessmentResponse(
        id = assessment.id,
        studentId = assessment.studentId,
        lessonSessionId = assessment.lessonSessionId,
        skill = assessment.skill,
        score = assessment.score.value,
        targetCefrLevel = assessment.targetCefrLevel,
        rubricNotes = assessment.rubricNotes,
        assessedAt = assessment.assessedAt,
    )

    fun toResponse(timeline: StudentProgressTimeline): StudentProgressTimelineResponse =
        StudentProgressTimelineResponse(
            studentId = timeline.studentId,
            currentCefrLevel = timeline.currentCefrLevel,
            skillSummaries = timeline.skillSummaries,
            entries = timeline.entries.map(::toResponse),
        )
}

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
