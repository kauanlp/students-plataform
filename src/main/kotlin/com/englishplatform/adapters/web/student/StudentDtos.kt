package com.englishplatform.adapters.web.student

import com.englishplatform.domain.shared.Money
import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.ClassGroup
import com.englishplatform.domain.student.ContractCreationSpec
import com.englishplatform.domain.student.ContractStatus
import com.englishplatform.domain.student.ContractType
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.domain.student.LearningGoal
import com.englishplatform.domain.student.LessonChannel
import com.englishplatform.domain.student.Student
import com.englishplatform.domain.student.StudentNote
import com.englishplatform.domain.student.StudentStatus
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class RegisterStudentRequest(
    @field:NotBlank val fullName: String,
    @field:NotBlank @field:Email val email: String,
    val phone: String? = null,
    @field:NotNull val cefrLevel: CefrLevel,
    @field:NotNull val learningGoal: LearningGoal,
    @field:NotBlank val timezone: String,
    @field:NotNull val preferredChannel: LessonChannel,
)

data class UpdateStudentStatusRequest(
    @field:NotNull val status: StudentStatus,
)

data class AddStudentNoteRequest(
    @field:NotBlank val content: String,
    val author: String = "teacher",
)

data class CreateContractRequest(
    @field:NotNull val type: ContractType,
    val totalCredits: Int? = null,
    val priceAmount: BigDecimal? = null,
    val currency: String = Money.DEFAULT_CURRENCY,
    val billingDayOfMonth: Int? = null,
    val validFrom: Instant? = null,
    val validUntil: Instant? = null,
)

data class CreateClassGroupRequest(
    @field:NotBlank val name: String,
    @field:NotNull val cefrLevel: CefrLevel,
    @field:NotNull val channel: LessonChannel,
    @field:Min(2) @field:Max(10) val maxStudents: Int = 4,
    val initialStudentIds: Set<UUID> = emptySet(),
)

data class AddGroupMemberRequest(
    @field:NotNull val studentId: UUID,
)

data class StudentResponse(
    val id: UUID,
    val fullName: String,
    val email: String,
    val phone: String?,
    val cefrLevel: CefrLevel,
    val learningGoal: LearningGoal,
    val timezone: String,
    val preferredChannel: LessonChannel,
    val status: StudentStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class StudentNoteResponse(
    val id: UUID,
    val studentId: UUID,
    val author: String,
    val content: String,
    val createdAt: Instant,
)

data class StudentDetailResponse(
    val student: StudentResponse,
    val notes: List<StudentNoteResponse>,
)

data class ContractResponse(
    val id: UUID,
    val studentId: UUID,
    val type: ContractType,
    val totalCredits: Int,
    val remainingCredits: Int,
    val priceAmount: BigDecimal,
    val currency: String,
    val billingDayOfMonth: Int?,
    val validFrom: Instant,
    val validUntil: Instant?,
    val status: ContractStatus,
    val createdAt: Instant,
)

data class ClassGroupResponse(
    val id: UUID,
    val name: String,
    val cefrLevel: CefrLevel,
    val channel: LessonChannel,
    val maxStudents: Int,
    val memberStudentIds: Set<UUID>,
    val active: Boolean,
    val createdAt: Instant,
)

object StudentWebMapper {
    fun toResponse(student: Student): StudentResponse = StudentResponse(
        id = student.id,
        fullName = student.fullName,
        email = student.email,
        phone = student.phone,
        cefrLevel = student.cefrLevel,
        learningGoal = student.learningGoal,
        timezone = student.timezone.id,
        preferredChannel = student.preferredChannel,
        status = student.status,
        createdAt = student.createdAt,
        updatedAt = student.updatedAt,
    )

    fun toResponse(note: StudentNote): StudentNoteResponse = StudentNoteResponse(
        id = note.id,
        studentId = note.studentId,
        author = note.author,
        content = note.content,
        createdAt = note.createdAt,
    )

    fun toResponse(contract: EnrollmentContract): ContractResponse = ContractResponse(
        id = contract.id,
        studentId = contract.studentId,
        type = contract.type,
        totalCredits = contract.totalCredits,
        remainingCredits = contract.remainingCredits,
        priceAmount = contract.price.toMajorUnits(),
        currency = contract.price.currency,
        billingDayOfMonth = contract.billingDayOfMonth,
        validFrom = contract.validFrom,
        validUntil = contract.validUntil,
        status = contract.status,
        createdAt = contract.createdAt,
    )

    fun toResponse(group: ClassGroup): ClassGroupResponse = ClassGroupResponse(
        id = group.id,
        name = group.name,
        cefrLevel = group.cefrLevel,
        channel = group.channel,
        maxStudents = group.maxStudents,
        memberStudentIds = group.memberStudentIds,
        active = group.active,
        createdAt = group.createdAt,
    )

    fun toContractSpec(
        studentId: UUID,
        request: CreateContractRequest,
        defaultValidFrom: Instant,
    ): ContractCreationSpec {
        val start = request.validFrom ?: defaultValidFrom
        val currency = request.currency.uppercase()
        return when (request.type) {
            ContractType.MONTHLY_FIXED -> ContractCreationSpec.MonthlyFixed(
                studentId = studentId,
                monthlyFee = Money.fromMajorUnits(request.priceAmount ?: BigDecimal.ZERO, currency),
                billingDayOfMonth = request.billingDayOfMonth ?: 0,
                validFrom = start,
                validUntil = request.validUntil,
            )
            ContractType.CREDIT_PACKAGE -> ContractCreationSpec.CreditPackage(
                studentId = studentId,
                totalCredits = request.totalCredits ?: 0,
                packagePrice = Money.fromMajorUnits(request.priceAmount ?: BigDecimal.ZERO, currency),
                validFrom = start,
                validUntil = request.validUntil,
            )
            ContractType.MAKEUP_CREDIT -> ContractCreationSpec.MakeupCredit(
                studentId = studentId,
                credits = request.totalCredits ?: 0,
                validFrom = start,
                validUntil = request.validUntil ?: start,
                currency = currency,
            )
        }
    }
}
