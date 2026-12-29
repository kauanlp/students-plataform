package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.curriculum.LessonAssignment
import com.englishplatform.domain.curriculum.LessonAssignmentRepository
import com.englishplatform.infrastructure.persistence.mapper.CurriculumAssessmentPersistenceMapper
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

@ApplicationScoped
class LessonAssignmentRepositoryAdapter(
    private val dao: LessonAssignmentPanacheDao,
) : LessonAssignmentRepository {
    override fun save(assignment: LessonAssignment): LessonAssignment {
        val merged = dao.getEntityManager().merge(CurriculumAssessmentPersistenceMapper.toEntity(assignment))
        dao.flush()
        return CurriculumAssessmentPersistenceMapper.toDomain(merged)
    }

    override fun findById(id: UUID): LessonAssignment? =
        dao.findById(id)?.let(CurriculumAssessmentPersistenceMapper::toDomain)

    override fun findByStudentId(studentId: UUID): List<LessonAssignment> =
        dao.list("studentId = ?1", Sort.descending("createdAt"), studentId)
            .map(CurriculumAssessmentPersistenceMapper::toDomain)
}
