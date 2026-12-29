package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.student.Student
import com.englishplatform.domain.student.StudentRepository
import com.englishplatform.domain.student.StudentStatus
import com.englishplatform.infrastructure.persistence.mapper.StudentPersistenceMapper
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

@ApplicationScoped
class StudentRepositoryAdapter(
    private val dao: StudentPanacheDao,
) : StudentRepository {
    override fun save(student: Student): Student {
        val merged = dao.getEntityManager().merge(StudentPersistenceMapper.toEntity(student))
        dao.flush()
        return StudentPersistenceMapper.toDomain(merged)
    }

    override fun findById(id: UUID): Student? =
        dao.findById(id)?.let(StudentPersistenceMapper::toDomain)

    override fun findByEmail(email: String): Student? =
        dao.find("email", email.trim().lowercase()).firstResult()?.let(StudentPersistenceMapper::toDomain)

    override fun findAll(status: StudentStatus?): List<Student> =
        if (status == null) {
            dao.listAll(Sort.by("fullName")).map(StudentPersistenceMapper::toDomain)
        } else {
            dao.list("status = ?1", Sort.by("fullName"), status).map(StudentPersistenceMapper::toDomain)
        }
}
