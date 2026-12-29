package com.englishplatform.application.student

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.domain.student.StudentRepository
import java.util.UUID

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
