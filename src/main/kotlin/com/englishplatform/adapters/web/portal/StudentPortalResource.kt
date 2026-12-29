package com.englishplatform.adapters.web.portal

import com.englishplatform.adapters.web.billing.BillingWebMapper
import com.englishplatform.adapters.web.billing.InvoiceResponse
import com.englishplatform.adapters.web.common.toHttpResponse
import com.englishplatform.adapters.web.curriculum.AssignmentResponse
import com.englishplatform.adapters.web.curriculum.CurriculumWebMapper
import com.englishplatform.adapters.web.scheduling.LessonResponse
import com.englishplatform.adapters.web.scheduling.SchedulingWebMapper
import com.englishplatform.adapters.web.student.ContractResponse
import com.englishplatform.adapters.web.student.StudentResponse
import com.englishplatform.adapters.web.student.StudentWebMapper
import com.englishplatform.application.portal.GetStudentPortalViewUseCase
import com.englishplatform.domain.curriculum.Material
import jakarta.ws.rs.GET
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import java.util.UUID

data class StudentPortalResponse(
    val student: StudentResponse,
    val upcomingLessons: List<LessonResponse>,
    val assignments: List<AssignmentResponse>,
    val materials: List<Material>,
    val activeContracts: List<ContractResponse>,
    val totalRemainingCredits: Int,
    val financialHistory: List<InvoiceResponse>,
)

@Path("/api/v1/portal/students")
@Produces(MediaType.APPLICATION_JSON)
class StudentPortalResource(
    private val getStudentPortalViewUseCase: GetStudentPortalViewUseCase,
) {
    @GET
    @Path("/{studentId}")
    fun getPortalView(@PathParam("studentId") studentId: UUID): Response =
        getStudentPortalViewUseCase.execute(studentId).toHttpResponse { view ->
            val studentZone = view.student.timezone
            StudentPortalResponse(
                student = StudentWebMapper.toResponse(view.student),
                upcomingLessons = view.upcomingLessons.map { SchedulingWebMapper.toResponse(it, studentZone) },
                assignments = view.assignments.map(CurriculumWebMapper::toResponse),
                materials = view.materials,
                activeContracts = view.activeContracts.map(StudentWebMapper::toResponse),
                totalRemainingCredits = view.totalRemainingCredits,
                financialHistory = view.financialHistory.map(BillingWebMapper::toResponse),
            )
        }
}
