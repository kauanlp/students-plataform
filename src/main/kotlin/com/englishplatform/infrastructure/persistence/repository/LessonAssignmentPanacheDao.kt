package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.infrastructure.persistence.entity.LessonAssignmentEntity
import io.quarkus.hibernate.orm.panache.kotlin.PanacheRepositoryBase
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

@ApplicationScoped
class LessonAssignmentPanacheDao : PanacheRepositoryBase<LessonAssignmentEntity, UUID>
