package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.domain.scheduling.LessonRepository
import com.englishplatform.domain.scheduling.LessonSession
import com.englishplatform.domain.scheduling.LessonStatus
import com.englishplatform.domain.shared.TimeInterval
import com.englishplatform.infrastructure.persistence.entity.LessonSessionEntity
import com.englishplatform.infrastructure.persistence.mapper.SchedulingPersistenceMapper
import io.quarkus.hibernate.orm.panache.kotlin.PanacheRepositoryBase
import io.quarkus.panache.common.Sort
import jakarta.enterprise.context.ApplicationScoped
import java.time.Instant
import java.util.UUID

@ApplicationScoped
class LessonSessionPanacheDao : PanacheRepositoryBase<LessonSessionEntity, UUID>

@ApplicationScoped
class LessonRepositoryAdapter(
    private val dao: LessonSessionPanacheDao,
) : LessonRepository {

    override fun save(lesson: LessonSession): LessonSession {
        val merged = dao.getEntityManager().merge(SchedulingPersistenceMapper.toEntity(lesson))
        dao.flush()
        return SchedulingPersistenceMapper.toDomain(merged)
    }

    override fun saveAll(lessons: List<LessonSession>): List<LessonSession> {
        val persisted = lessons.map { lesson ->
            dao.getEntityManager().merge(SchedulingPersistenceMapper.toEntity(lesson))
        }
        dao.flush()
        return persisted.map(SchedulingPersistenceMapper::toDomain)
    }

    override fun findById(id: UUID): LessonSession? =
        dao.findById(id)?.let(SchedulingPersistenceMapper::toDomain)

    override fun findByStudentId(studentId: UUID): List<LessonSession> =
        dao.list("studentId = ?1", Sort.descending("scheduledStart"), studentId)
            .map(SchedulingPersistenceMapper::toDomain)

    override fun findUpcomingByStudentId(studentId: UUID, from: Instant): List<LessonSession> =
        dao.list(
            "studentId = ?1 and status = ?2 and scheduledStart >= ?3",
            Sort.ascending("scheduledStart"),
            studentId,
            LessonStatus.SCHEDULED,
            from,
        ).map(SchedulingPersistenceMapper::toDomain)

    override fun findConflictingActiveLessons(
        interval: TimeInterval,
        excludeLessonId: UUID?,
    ): List<LessonSession> {
        val entities = if (excludeLessonId == null) {
            dao.list(
                "status = ?1 and scheduledStart < ?2 and scheduledEnd > ?3",
                LessonStatus.SCHEDULED,
                interval.end,
                interval.start,
            )
        } else {
            dao.list(
                "status = ?1 and id <> ?2 and scheduledStart < ?3 and scheduledEnd > ?4",
                LessonStatus.SCHEDULED,
                excludeLessonId,
                interval.end,
                interval.start,
            )
        }
        return entities.map(SchedulingPersistenceMapper::toDomain)
    }

    override fun findBetween(from: Instant, to: Instant): List<LessonSession> =
        dao.list(
            "scheduledStart >= ?1 and scheduledStart <= ?2",
            Sort.ascending("scheduledStart"),
            from,
            to,
        ).map(SchedulingPersistenceMapper::toDomain)
}
