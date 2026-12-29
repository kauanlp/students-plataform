package com.englishplatform.domain.student

import java.util.UUID

interface ContractRepository {
    fun save(contract: EnrollmentContract): EnrollmentContract
    fun findById(id: UUID): EnrollmentContract?
    fun findByStudentId(studentId: UUID): List<EnrollmentContract>
    fun findActiveByStudentId(studentId: UUID): List<EnrollmentContract>
}
