package com.englishplatform.application.student

import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DateTimeConverter
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.ClassGroup
import com.englishplatform.domain.student.ClassGroupRepository
import com.englishplatform.domain.student.LearningGoal
import com.englishplatform.domain.student.LessonChannel
import com.englishplatform.domain.student.Student
import com.englishplatform.domain.student.StudentNote
import com.englishplatform.domain.student.StudentNoteRepository
import com.englishplatform.domain.student.StudentRepository
import com.englishplatform.domain.student.StudentStatus
import java.util.UUID

data class RegisterStudentCommand(
    val fullName: String,
    val email: String,
    val phone: String?,
    val cefrLevel: CefrLevel,
    val learningGoal: LearningGoal,
    val timezone: String,
    val preferredChannel: LessonChannel,
)

class RegisterStudentUseCase(
    private val studentRepository: StudentRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
) {
    fun execute(command: RegisterStudentCommand): DomainResult<Student> {
        val normalizedEmail = command.email.trim().lowercase()
        if (command.fullName.isBlank()) {
            return DomainError.ValidationError("fullName", "Student name cannot be blank").asFailure()
        }
        return DateTimeConverter.parseZoneId(command.timezone).flatMap { zoneId ->
            transactionRunner.inTransaction {
                if (studentRepository.findByEmail(normalizedEmail) != null) {
                    return@inTransaction DomainError.Conflict(
                        message = "A student with email '$normalizedEmail' already exists",
                        code = "EMAIL_ALREADY_EXISTS",
                    ).asFailure()
                }
                val now = clock.now()
                val student = Student(
                    id = UUID.randomUUID(),
                    fullName = command.fullName.trim(),
                    email = normalizedEmail,
                    phone = command.phone?.trim()?.takeIf { it.isNotEmpty() },
                    cefrLevel = command.cefrLevel,
                    learningGoal = command.learningGoal,
                    timezone = zoneId,
                    preferredChannel = command.preferredChannel,
                    status = StudentStatus.ACTIVE,
                    createdAt = now,
                    updatedAt = now,
                )
                studentRepository.save(student).asSuccess()
            }
        }
    }
}

class UpdateStudentStatusUseCase(
    private val studentRepository: StudentRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
) {
    fun execute(studentId: UUID, targetStatus: StudentStatus): DomainResult<Student> =
        transactionRunner.inTransaction {
            val student = studentRepository.findById(studentId)
                ?: return@inTransaction DomainError.NotFound("Student", studentId.toString()).asFailure()
            student.transitionStatus(targetStatus, clock.now()).flatMap { updated ->
                studentRepository.save(updated).asSuccess()
            }
        }
}

class AddStudentNoteUseCase(
    private val studentRepository: StudentRepository,
    private val noteRepository: StudentNoteRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
) {
    fun execute(studentId: UUID, author: String, content: String): DomainResult<StudentNote> {
        if (content.isBlank()) {
            return DomainError.ValidationError("content", "Note content cannot be blank").asFailure()
        }
        return transactionRunner.inTransaction {
            if (studentRepository.findById(studentId) == null) {
                return@inTransaction DomainError.NotFound("Student", studentId.toString()).asFailure()
            }
            val note = StudentNote(
                id = UUID.randomUUID(),
                studentId = studentId,
                author = author.ifBlank { "teacher" },
                content = content.trim(),
                createdAt = clock.now(),
            )
            noteRepository.save(note).asSuccess()
        }
    }
}

class GetStudentDetailsUseCase(
    private val studentRepository: StudentRepository,
    private val noteRepository: StudentNoteRepository,
) {
    data class StudentWithNotes(
        val student: Student,
        val notes: List<StudentNote>,
    )

    fun getById(studentId: UUID): DomainResult<StudentWithNotes> {
        val student = studentRepository.findById(studentId)
            ?: return DomainError.NotFound("Student", studentId.toString()).asFailure()
        return StudentWithNotes(student, noteRepository.findByStudentId(studentId)).asSuccess()
    }

    fun list(status: StudentStatus?): List<Student> = studentRepository.findAll(status)
}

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
