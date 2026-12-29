package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.assessment.SkillAssessment
import com.englishplatform.domain.assessment.SkillAssessmentRepository
import com.englishplatform.domain.curriculum.LessonAssignment
import com.englishplatform.domain.curriculum.LessonAssignmentRepository
import com.englishplatform.domain.curriculum.Material
import com.englishplatform.domain.curriculum.MaterialRepository
import com.englishplatform.domain.curriculum.MaterialType
import com.englishplatform.domain.curriculum.StudyTrack
import com.englishplatform.domain.curriculum.StudyTrackRepository
import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.infrastructure.persistence.entity.LessonAssignmentEntity
import com.englishplatform.infrastructure.persistence.entity.MaterialEntity
import com.englishplatform.infrastructure.persistence.entity.SkillAssessmentEntity
import com.englishplatform.infrastructure.persistence.entity.StudyTrackEntity
import com.englishplatform.infrastructure.persistence.mapper.CurriculumAssessmentPersistenceMapper
import io.quarkus.hibernate.orm.panache.kotlin.PanacheRepositoryBase
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

@ApplicationScoped
class StudyTrackPanacheDao : PanacheRepositoryBase<StudyTrackEntity, UUID>

@ApplicationScoped
class MaterialPanacheDao : PanacheRepositoryBase<MaterialEntity, UUID>

@ApplicationScoped
class LessonAssignmentPanacheDao : PanacheRepositoryBase<LessonAssignmentEntity, UUID>

@ApplicationScoped
class SkillAssessmentPanacheDao : PanacheRepositoryBase<SkillAssessmentEntity, UUID>

@ApplicationScoped
class StudyTrackRepositoryAdapter(
    private val dao: StudyTrackPanacheDao,
) : StudyTrackRepository {
    override fun save(track: StudyTrack): StudyTrack {
        val merged = dao.getEntityManager().merge(CurriculumAssessmentPersistenceMapper.toEntity(track))
        dao.flush()
        return CurriculumAssessmentPersistenceMapper.toDomain(merged)
    }

    override fun findById(id: UUID): StudyTrack? =
        dao.findById(id)?.let(CurriculumAssessmentPersistenceMapper::toDomain)

    override fun findByLevel(cefrLevel: CefrLevel?): List<StudyTrack> =
        if (cefrLevel == null) {
            dao.listAll(Sort.by("cefrLevel").and("title")).map(CurriculumAssessmentPersistenceMapper::toDomain)
        } else {
            dao.list("cefrLevel = ?1", Sort.by("title"), cefrLevel).map(CurriculumAssessmentPersistenceMapper::toDomain)
        }
}

@ApplicationScoped
class MaterialRepositoryAdapter(
    private val dao: MaterialPanacheDao,
) : MaterialRepository {
    override fun save(material: Material): Material {
        val merged = dao.getEntityManager().merge(CurriculumAssessmentPersistenceMapper.toEntity(material))
        dao.flush()
        return CurriculumAssessmentPersistenceMapper.toDomain(merged)
    }

    override fun findById(id: UUID): Material? =
        dao.findById(id)?.let(CurriculumAssessmentPersistenceMapper::toDomain)

    override fun findByFilters(cefrLevel: CefrLevel?, type: MaterialType?): List<Material> = when {
        cefrLevel != null && type != null ->
            dao.list("cefrLevel = ?1 and materialType = ?2", Sort.by("title"), cefrLevel, type)
        cefrLevel != null ->
            dao.list("cefrLevel = ?1", Sort.by("title"), cefrLevel)
        type != null ->
            dao.list("materialType = ?1", Sort.by("title"), type)
        else -> dao.listAll(Sort.by("title"))
    }.map(CurriculumAssessmentPersistenceMapper::toDomain)

    override fun findByIds(ids: Collection<UUID>): List<Material> =
        if (ids.isEmpty()) emptyList()
        else dao.list("id in ?1", ids).map(CurriculumAssessmentPersistenceMapper::toDomain)
}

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
