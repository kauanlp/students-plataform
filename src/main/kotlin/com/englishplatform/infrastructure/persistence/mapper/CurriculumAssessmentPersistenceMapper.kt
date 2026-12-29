package com.englishplatform.infrastructure.persistence.mapper

import com.englishplatform.domain.assessment.SkillAssessment
import com.englishplatform.domain.assessment.SkillScore
import com.englishplatform.domain.curriculum.LessonAssignment
import com.englishplatform.domain.curriculum.Material
import com.englishplatform.domain.curriculum.StudyTrack
import com.englishplatform.infrastructure.persistence.entity.LessonAssignmentEntity
import com.englishplatform.infrastructure.persistence.entity.MaterialEntity
import com.englishplatform.infrastructure.persistence.entity.SkillAssessmentEntity
import com.englishplatform.infrastructure.persistence.entity.StudyTrackEntity

object CurriculumAssessmentPersistenceMapper {
    fun toDomain(entity: StudyTrackEntity): StudyTrack = StudyTrack(
        id = entity.id,
        title = entity.title,
        cefrLevel = entity.cefrLevel,
        description = entity.description,
        topics = entity.topics.toList(),
        createdAt = entity.createdAt,
    )

    fun toEntity(domain: StudyTrack): StudyTrackEntity = StudyTrackEntity(
        id = domain.id,
        title = domain.title,
        cefrLevel = domain.cefrLevel,
        description = domain.description,
        topics = domain.topics.toMutableList(),
        createdAt = domain.createdAt,
    )

    fun toDomain(entity: MaterialEntity): Material = Material(
        id = entity.id,
        title = entity.title,
        type = entity.materialType,
        resourceUrl = entity.resourceUrl,
        cefrLevel = entity.cefrLevel,
        tags = entity.tags.toSet(),
        description = entity.description,
        createdAt = entity.createdAt,
    )

    fun toEntity(domain: Material): MaterialEntity = MaterialEntity(
        id = domain.id,
        title = domain.title,
        materialType = domain.type,
        resourceUrl = domain.resourceUrl,
        cefrLevel = domain.cefrLevel,
        tags = domain.tags.toMutableSet(),
        description = domain.description,
        createdAt = domain.createdAt,
    )

    fun toDomain(entity: LessonAssignmentEntity): LessonAssignment = LessonAssignment(
        id = entity.id,
        studentId = entity.studentId,
        lessonSessionId = entity.lessonSessionId,
        materialId = entity.materialId,
        title = entity.title,
        instructions = entity.instructions,
        dueAt = entity.dueAt,
        status = entity.status,
        submissionNotes = entity.submissionNotes,
        teacherFeedback = entity.teacherFeedback,
        submittedAt = entity.submittedAt,
        reviewedAt = entity.reviewedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
    )

    fun toEntity(domain: LessonAssignment): LessonAssignmentEntity = LessonAssignmentEntity(
        id = domain.id,
        studentId = domain.studentId,
        lessonSessionId = domain.lessonSessionId,
        materialId = domain.materialId,
        title = domain.title,
        instructions = domain.instructions,
        dueAt = domain.dueAt,
        status = domain.status,
        submissionNotes = domain.submissionNotes,
        teacherFeedback = domain.teacherFeedback,
        submittedAt = domain.submittedAt,
        reviewedAt = domain.reviewedAt,
        createdAt = domain.createdAt,
        updatedAt = domain.updatedAt,
    )

    fun toDomain(entity: SkillAssessmentEntity): SkillAssessment = SkillAssessment(
        id = entity.id,
        studentId = entity.studentId,
        lessonSessionId = entity.lessonSessionId,
        skill = entity.skill,
        score = SkillScore.fromPersisted(entity.score),
        targetCefrLevel = entity.targetCefrLevel,
        rubricNotes = entity.rubricNotes,
        assessedAt = entity.assessedAt,
    )

    fun toEntity(domain: SkillAssessment): SkillAssessmentEntity = SkillAssessmentEntity(
        id = domain.id,
        studentId = domain.studentId,
        lessonSessionId = domain.lessonSessionId,
        skill = domain.skill,
        score = domain.score.value,
        targetCefrLevel = domain.targetCefrLevel,
        rubricNotes = domain.rubricNotes,
        assessedAt = domain.assessedAt,
    )
}
