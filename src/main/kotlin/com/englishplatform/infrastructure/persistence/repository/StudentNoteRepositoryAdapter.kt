package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.student.StudentNote
import com.englishplatform.domain.student.StudentNoteRepository
import com.englishplatform.infrastructure.persistence.mapper.StudentPersistenceMapper
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

@ApplicationScoped
class StudentNoteRepositoryAdapter(
    private val dao: StudentNotePanacheDao,
) : StudentNoteRepository {
    override fun save(note: StudentNote): StudentNote {
        val entity = StudentPersistenceMapper.toEntity(note)
        dao.persistAndFlush(entity)
        return StudentPersistenceMapper.toDomain(entity)
    }

    override fun findByStudentId(studentId: UUID): List<StudentNote> =
        dao.list("studentId = ?1", Sort.descending("createdAt"), studentId)
            .map(StudentPersistenceMapper::toDomain)
}
