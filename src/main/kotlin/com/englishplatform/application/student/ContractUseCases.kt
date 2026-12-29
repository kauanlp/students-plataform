package com.englishplatform.application.student

import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.ContractCreationSpec
import com.englishplatform.domain.student.ContractFactory
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.domain.student.StudentRepository
import java.util.UUID

class CreateContractUseCase(
    private val studentRepository: StudentRepository,
    private val contractRepository: ContractRepository,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
) {
    fun execute(spec: ContractCreationSpec): DomainResult<EnrollmentContract> =
        transactionRunner.inTransaction {
            val student = studentRepository.findById(spec.studentId)
                ?: return@inTransaction DomainError.NotFound("Student", spec.studentId.toString()).asFailure()
            if (!student.isActive()) {
                return@inTransaction DomainError.RuleViolation(
                    rule = "STUDENT_NOT_ACTIVE",
                    message = "Cannot create contract for ${student.status} student ${student.id}",
                ).asFailure()
            }
            ContractFactory.create(spec, clock.now()).flatMap { contract ->
                contractRepository.save(contract).asSuccess()
            }
        }
}

class ListStudentContractsUseCase(
    private val studentRepository: StudentRepository,
    private val contractRepository: ContractRepository,
) {
    fun execute(studentId: UUID): DomainResult<List<EnrollmentContract>> {
        if (studentRepository.findById(studentId) == null) {
            return DomainError.NotFound("Student", studentId.toString()).asFailure()
        }
        return contractRepository.findByStudentId(studentId).asSuccess()
    }
}
