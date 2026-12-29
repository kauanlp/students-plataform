package com.englishplatform.domain.student

import java.util.UUID

interface StudentRepository {
    fun save(student: Student): Student
    fun findById(id: UUID): Student?
    fun findByEmail(email: String): Student?
    fun findAll(status: StudentStatus? = null): List<Student>
}
