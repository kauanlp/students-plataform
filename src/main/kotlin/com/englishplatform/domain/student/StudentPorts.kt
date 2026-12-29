package com.englishplatform.domain.student

import java.util.UUID

interface StudentRepository {
    fun save(student: Student): Student
    fun findById(id: UUID): Student?
    fun findByEmail(email: String): Student?
    fun findAll(status: StudentStatus? = null): List<Student>
}

interface StudentNoteRepository {
    fun save(note: StudentNote): StudentNote
    fun findByStudentId(studentId: UUID): List<StudentNote>
}

interface ContractRepository {
    fun save(contract: EnrollmentContract): EnrollmentContract
    fun findById(id: UUID): EnrollmentContract?
    fun findByStudentId(studentId: UUID): List<EnrollmentContract>
    fun findActiveByStudentId(studentId: UUID): List<EnrollmentContract>
}

interface ClassGroupRepository {
    fun save(group: ClassGroup): ClassGroup
    fun findById(id: UUID): ClassGroup?
    fun findAllActive(): List<ClassGroup>
}
