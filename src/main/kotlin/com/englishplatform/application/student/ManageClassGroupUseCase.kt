package com.englishplatform.application.student

import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.ClassGroup
import com.englishplatform.domain.student.ClassGroupRepository
import com.englishplatform.domain.student.LessonChannel
import com.englishplatform.domain.student.Student
import com.englishplatform.domain.student.StudentRepository
import java.util.UUID

class ManageClassGroupUseCase(
    private val classGroupRepository: ClassGroupRepository,
    private val studentRepository: StudentRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
) {
    fun createGroup(
        name: String,
        cefrLevel: CefrLevel,
        channel: LessonChannel,
        maxStudents: Int,
        initialStudentIds: Set<UUID>,
    ): DomainResult<ClassGroup> {
        if (name.isBlank()) {
            return DomainError.ValidationError("name", "Group name cannot be blank").asFailure()
        }
        if (maxStudents !in 2..10) {
            return DomainError.ValidationError("maxStudents", "Small group capacity must be between 2 and 10").asFailure()
        }
        if (initialStudentIds.size > maxStudents) {
            return DomainError.ValidationError("initialStudentIds", "Initial members exceed group capacity").asFailure()
        }
        return transactionRunner.inTransaction {
            for (studentId in initialStudentIds) {
                val student = studentRepository.findById(studentId)
                    ?: return@inTransaction DomainError.NotFound("Student", studentId.toString()).asFailure()
                if (!student.isActive()) {
                    return@inTransaction DomainError.RuleViolation(
                        "STUDENT_NOT_ACTIVE",
                        "Student ${student.id} is ${student.status} and cannot join a class group",
                    ).asFailure()
                }
            }
            val group = ClassGroup(
                id = UUID.randomUUID(),
                name = name.trim(),
                cefrLevel = cefrLevel,
                channel = channel,
                maxStudents = maxStudents,
                memberStudentIds = initialStudentIds,
                active = true,
                createdAt = clock.now(),
            )
            classGroupRepository.save(group).asSuccess()
        }
    }

    fun addStudentToGroup(groupId: UUID, studentId: UUID): DomainResult<ClassGroup> =
        transactionRunner.inTransaction {
            val group = classGroupRepository.findById(groupId)
                ?: return@inTransaction DomainError.NotFound("ClassGroup", groupId.toString()).asFailure()
            val student = studentRepository.findById(studentId)
                ?: return@inTransaction DomainError.NotFound("Student", studentId.toString()).asFailure()
            if (!student.isActive()) {
                return@inTransaction DomainError.RuleViolation(
                    "STUDENT_NOT_ACTIVE",
                    "Student $studentId must be ACTIVE to join a group",
                ).asFailure()
            }
            group.addMember(studentId).flatMap { updated ->
                classGroupRepository.save(updated).asSuccess()
            }
        }
}
