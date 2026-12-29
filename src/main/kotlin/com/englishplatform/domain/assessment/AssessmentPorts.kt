package com.englishplatform.domain.assessment

import java.util.UUID

interface SkillAssessmentRepository {
    fun save(assessment: SkillAssessment): SkillAssessment
    fun findByStudentId(studentId: UUID): List<SkillAssessment>
}
