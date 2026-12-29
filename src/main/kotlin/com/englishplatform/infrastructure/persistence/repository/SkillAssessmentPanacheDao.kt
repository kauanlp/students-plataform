package com.englishplatform.infrastructure.persistence.repository

import com.englishplatform.infrastructure.persistence.entity.SkillAssessmentEntity
import io.quarkus.hibernate.orm.panache.kotlin.PanacheRepositoryBase
import jakarta.enterprise.context.ApplicationScoped
import java.util.UUID

@ApplicationScoped
class SkillAssessmentPanacheDao : PanacheRepositoryBase<SkillAssessmentEntity, UUID>
