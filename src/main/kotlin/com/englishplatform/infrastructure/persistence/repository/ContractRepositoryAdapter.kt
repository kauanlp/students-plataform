package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.ContractStatus
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.infrastructure.persistence.mapper.StudentPersistenceMapper
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

@ApplicationScoped
class ContractRepositoryAdapter(
    private val dao: ContractPanacheDao,
) : ContractRepository {
    override fun save(contract: EnrollmentContract): EnrollmentContract {
        val entity = StudentPersistenceMapper.toEntity(contract)
        val persisted = if (dao.findById(contract.id) == null) {
            dao.persistAndFlush(entity)
            entity
        } else {
            val merged = dao.getEntityManager().merge(entity)
            dao.flush()
            merged
        }
        return StudentPersistenceMapper.toDomain(persisted)
    }

    override fun findById(id: UUID): EnrollmentContract? =
        dao.findById(id)?.let(StudentPersistenceMapper::toDomain)

    override fun findByStudentId(studentId: UUID): List<EnrollmentContract> =
        dao.list("studentId = ?1", Sort.descending("createdAt"), studentId)
            .map(StudentPersistenceMapper::toDomain)

    override fun findActiveByStudentId(studentId: UUID): List<EnrollmentContract> =
        dao.list("studentId = ?1 and status = ?2", Sort.ascending("validUntil"), studentId, ContractStatus.ACTIVE)
            .map(StudentPersistenceMapper::toDomain)
}
