package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.curriculum.Material
import com.englishplatform.domain.curriculum.MaterialRepository
import com.englishplatform.domain.curriculum.MaterialType
import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.infrastructure.persistence.mapper.CurriculumAssessmentPersistenceMapper
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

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
