package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.curriculum.StudyTrack
import com.englishplatform.domain.curriculum.StudyTrackRepository
import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.infrastructure.persistence.mapper.CurriculumAssessmentPersistenceMapper
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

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
