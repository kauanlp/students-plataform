package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.infrastructure.persistence.entity.StudyTrackEntity
import io.quarkus.hibernate.orm.panache.kotlin.PanacheRepositoryBase
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

@ApplicationScoped
class StudyTrackPanacheDao : PanacheRepositoryBase<StudyTrackEntity, UUID>
