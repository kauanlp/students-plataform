package com.englishplatform.application.student

import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DateTimeConverter
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.Student
import com.englishplatform.domain.student.StudentRepository
import com.englishplatform.domain.student.StudentStatus
import java.util.UUID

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
