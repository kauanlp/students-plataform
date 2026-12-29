package com.englishplatform.adapters.web.student

import com.englishplatform.domain.shared.Money
import com.englishplatform.domain.student.ClassGroup
import com.englishplatform.domain.student.ContractCreationSpec
import com.englishplatform.domain.student.ContractType
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.domain.student.Student
import com.englishplatform.domain.student.StudentNote
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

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
