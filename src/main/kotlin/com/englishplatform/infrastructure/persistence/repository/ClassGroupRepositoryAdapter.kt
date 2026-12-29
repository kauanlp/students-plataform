package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.student.ClassGroup
import com.englishplatform.domain.student.ClassGroupRepository
import com.englishplatform.infrastructure.persistence.mapper.StudentPersistenceMapper
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

@ApplicationScoped
class ClassGroupRepositoryAdapter(
    private val dao: ClassGroupPanacheDao,
) : ClassGroupRepository {
    override fun save(group: ClassGroup): ClassGroup {
        val merged = dao.getEntityManager().merge(StudentPersistenceMapper.toEntity(group))
        dao.flush()
        return StudentPersistenceMapper.toDomain(merged)
    }

    override fun findById(id: UUID): ClassGroup? =
        dao.findById(id)?.let(StudentPersistenceMapper::toDomain)

    override fun findAllActive(): List<ClassGroup> =
        dao.list("active = true", Sort.by("name")).map(StudentPersistenceMapper::toDomain)
}
