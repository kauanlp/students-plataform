package com.englishplatform.infrastructure.persistence.mapper

import com.englishplatform.domain.shared.Money
import com.englishplatform.domain.student.ClassGroup
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.domain.student.Student
import com.englishplatform.domain.student.StudentNote
import com.englishplatform.infrastructure.persistence.entity.ClassGroupEntity
import com.englishplatform.infrastructure.persistence.entity.EnrollmentContractEntity
import com.englishplatform.infrastructure.persistence.entity.StudentEntity
import com.englishplatform.infrastructure.persistence.entity.StudentNoteEntity
import java.time.ZoneId

object StudentPersistenceMapper {
    fun toDomain(entity: StudentEntity): Student = Student(
        id = entity.id,
        fullName = entity.fullName,
        email = entity.email,
        phone = entity.phone,
        cefrLevel = entity.cefrLevel,
        learningGoal = entity.learningGoal,
        timezone = ZoneId.of(entity.timezone),
        preferredChannel = entity.preferredChannel,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
    )

    fun toEntity(domain: Student): StudentEntity = StudentEntity(
        id = domain.id,
        fullName = domain.fullName,
        email = domain.email,
        phone = domain.phone,
        cefrLevel = domain.cefrLevel,
        learningGoal = domain.learningGoal,
        timezone = domain.timezone.id,
        preferredChannel = domain.preferredChannel,
        status = domain.status,
        createdAt = domain.createdAt,
        updatedAt = domain.updatedAt,
    )

    fun toDomain(entity: StudentNoteEntity): StudentNote = StudentNote(
        id = entity.id,
        studentId = entity.studentId,
        author = entity.author,
        content = entity.content,
        createdAt = entity.createdAt,
    )

    fun toEntity(domain: StudentNote): StudentNoteEntity = StudentNoteEntity(
        id = domain.id,
        studentId = domain.studentId,
        author = domain.author,
        content = domain.content,
        createdAt = domain.createdAt,
    )

    fun toDomain(entity: EnrollmentContractEntity): EnrollmentContract = EnrollmentContract(
        id = entity.id,
        studentId = entity.studentId,
        type = entity.contractType,
        totalCredits = entity.totalCredits,
        remainingCredits = entity.remainingCredits,
        price = Money(entity.priceMinorUnits, entity.currency),
        billingDayOfMonth = entity.billingDayOfMonth,
        validFrom = entity.validFrom,
        validUntil = entity.validUntil,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
        version = entity.version,
    )

    fun toEntity(domain: EnrollmentContract): EnrollmentContractEntity = EnrollmentContractEntity(
        id = domain.id,
        studentId = domain.studentId,
        contractType = domain.type,
        totalCredits = domain.totalCredits,
        remainingCredits = domain.remainingCredits,
        priceMinorUnits = domain.price.amountMinorUnits,
        currency = domain.price.currency,
        billingDayOfMonth = domain.billingDayOfMonth,
        validFrom = domain.validFrom,
        validUntil = domain.validUntil,
        status = domain.status,
        createdAt = domain.createdAt,
        updatedAt = domain.updatedAt,
        version = domain.version,
    )

    fun toDomain(entity: ClassGroupEntity): ClassGroup = ClassGroup(
        id = entity.id,
        name = entity.name,
        cefrLevel = entity.cefrLevel,
        channel = entity.channel,
        maxStudents = entity.maxStudents,
        memberStudentIds = entity.memberStudentIds.toSet(),
        active = entity.active,
        createdAt = entity.createdAt,
    )

    fun toEntity(domain: ClassGroup): ClassGroupEntity = ClassGroupEntity(
        id = domain.id,
        name = domain.name,
        cefrLevel = domain.cefrLevel,
        channel = domain.channel,
        maxStudents = domain.maxStudents,
        memberStudentIds = domain.memberStudentIds.toMutableSet(),
        active = domain.active,
        createdAt = domain.createdAt,
    )
}
