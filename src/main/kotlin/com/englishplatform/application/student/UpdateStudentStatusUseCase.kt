package com.englishplatform.application.student

import com.englishplatform.domain.shared.ClockPort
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
