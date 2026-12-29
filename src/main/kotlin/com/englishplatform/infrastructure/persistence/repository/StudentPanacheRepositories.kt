package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.student.ClassGroup
import com.englishplatform.domain.student.ClassGroupRepository
import com.englishplatform.domain.student.ContractRepository
import com.englishplatform.domain.student.ContractStatus
import com.englishplatform.domain.student.EnrollmentContract
import com.englishplatform.domain.student.Student
import com.englishplatform.domain.student.StudentNote
import com.englishplatform.domain.student.StudentNoteRepository
import com.englishplatform.domain.student.StudentRepository
import com.englishplatform.domain.student.StudentStatus
import com.englishplatform.infrastructure.persistence.entity.ClassGroupEntity
import com.englishplatform.infrastructure.persistence.entity.EnrollmentContractEntity
import com.englishplatform.infrastructure.persistence.entity.StudentEntity
import com.englishplatform.infrastructure.persistence.entity.StudentNoteEntity
import com.englishplatform.infrastructure.persistence.mapper.StudentPersistenceMapper
import io.quarkus.hibernate.orm.panache.kotlin.PanacheRepositoryBase
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

@ApplicationScoped
class StudentPanacheDao : PanacheRepositoryBase<StudentEntity, UUID>

@ApplicationScoped
class StudentNotePanacheDao : PanacheRepositoryBase<StudentNoteEntity, UUID>

@ApplicationScoped
class ContractPanacheDao : PanacheRepositoryBase<EnrollmentContractEntity, UUID>

@ApplicationScoped
class ClassGroupPanacheDao : PanacheRepositoryBase<ClassGroupEntity, UUID>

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
