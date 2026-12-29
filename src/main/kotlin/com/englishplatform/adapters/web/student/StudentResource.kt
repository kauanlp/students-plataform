package com.englishplatform.adapters.web.student

import com.englishplatform.adapters.web.common.toHttpResponse
import com.englishplatform.application.student.AddStudentNoteUseCase
import com.englishplatform.application.student.CreateContractUseCase
import com.englishplatform.application.student.GetStudentDetailsUseCase
import com.englishplatform.application.student.ListStudentContractsUseCase
import com.englishplatform.application.student.ManageClassGroupUseCase
import com.englishplatform.application.student.RegisterStudentCommand
import com.englishplatform.application.student.RegisterStudentUseCase
import com.englishplatform.application.student.UpdateStudentStatusUseCase
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.student.StudentStatus
import jakarta.validation.Valid
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.GET
import jakarta.ws.rs.PATCH
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import java.util.UUID

@Path("/api/v1/students")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
class StudentResource(
    private val registerStudentUseCase: RegisterStudentUseCase,
    private val updateStudentStatusUseCase: UpdateStudentStatusUseCase,
    private val addStudentNoteUseCase: AddStudentNoteUseCase,
    private val getStudentDetailsUseCase: GetStudentDetailsUseCase,
    private val createContractUseCase: CreateContractUseCase,
    private val listStudentContractsUseCase: ListStudentContractsUseCase,
    private val clock: ClockPort,
) {
    @POST
    fun register(@Valid request: RegisterStudentRequest): Response =
        registerStudentUseCase.execute(
            RegisterStudentCommand(
                fullName = request.fullName,
                email = request.email,
                phone = request.phone,
                cefrLevel = request.cefrLevel,
                learningGoal = request.learningGoal,
                timezone = request.timezone,
                preferredChannel = request.preferredChannel,
            ),
        ).toHttpResponse(Response.Status.CREATED, StudentWebMapper::toResponse)

    @GET
    fun list(@QueryParam("status") status: StudentStatus?): List<StudentResponse> =
        getStudentDetailsUseCase.list(status).map(StudentWebMapper::toResponse)

    @GET
    @Path("/{id}")
    fun getById(@PathParam("id") id: UUID): Response =
        getStudentDetailsUseCase.getById(id).toHttpResponse { detail ->
            StudentDetailResponse(
                student = StudentWebMapper.toResponse(detail.student),
                notes = detail.notes.map(StudentWebMapper::toResponse),
            )
        }

    @PATCH
    @Path("/{id}/status")
    fun updateStatus(
        @PathParam("id") id: UUID,
        @Valid request: UpdateStudentStatusRequest,
    ): Response =
        updateStudentStatusUseCase.execute(id, request.status)
            .toHttpResponse(Response.Status.OK, StudentWebMapper::toResponse)

    @POST
    @Path("/{id}/notes")
    fun addNote(
        @PathParam("id") id: UUID,
        @Valid request: AddStudentNoteRequest,
    ): Response =
        addStudentNoteUseCase.execute(id, request.author, request.content)
            .toHttpResponse(Response.Status.CREATED, StudentWebMapper::toResponse)

    @POST
    @Path("/{id}/contracts")
    fun createContract(
        @PathParam("id") id: UUID,
        @Valid request: CreateContractRequest,
    ): Response {
        val spec = StudentWebMapper.toContractSpec(id, request, clock.now())
        return createContractUseCase.execute(spec)
            .toHttpResponse(Response.Status.CREATED, StudentWebMapper::toResponse)
    }

    @GET
    @Path("/{id}/contracts")
    fun listContracts(@PathParam("id") id: UUID): Response =
        listStudentContractsUseCase.execute(id)
            .toHttpResponse { contracts -> contracts.map(StudentWebMapper::toResponse) }
}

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
