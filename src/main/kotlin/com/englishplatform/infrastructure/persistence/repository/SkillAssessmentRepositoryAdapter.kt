package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.assessment.SkillAssessment
import com.englishplatform.domain.assessment.SkillAssessmentRepository
import com.englishplatform.infrastructure.persistence.mapper.CurriculumAssessmentPersistenceMapper
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

@ApplicationScoped
class SkillAssessmentRepositoryAdapter(
    private val dao: SkillAssessmentPanacheDao,
) : SkillAssessmentRepository {
    override fun save(assessment: SkillAssessment): SkillAssessment {
        val entity = CurriculumAssessmentPersistenceMapper.toEntity(assessment)
        dao.persistAndFlush(entity)
        return CurriculumAssessmentPersistenceMapper.toDomain(entity)
    }

    override fun findByStudentId(studentId: UUID): List<SkillAssessment> =
        dao.list("studentId = ?1", Sort.ascending("assessedAt"), studentId)
            .map(CurriculumAssessmentPersistenceMapper::toDomain)
}
