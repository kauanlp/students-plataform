package com.englishplatform.adapters.web.assessment

import com.englishplatform.domain.assessment.SkillAssessment
import com.englishplatform.domain.assessment.StudentProgressTimeline

object AssessmentWebMapper {
    fun toResponse(assessment: SkillAssessment): SkillAssessmentResponse = SkillAssessmentResponse(
        id = assessment.id,
        studentId = assessment.studentId,
        lessonSessionId = assessment.lessonSessionId,
        skill = assessment.skill,
        score = assessment.score.value,
        targetCefrLevel = assessment.targetCefrLevel,
        rubricNotes = assessment.rubricNotes,
        assessedAt = assessment.assessedAt,
    )

    fun toResponse(timeline: StudentProgressTimeline): StudentProgressTimelineResponse =
        StudentProgressTimelineResponse(
            studentId = timeline.studentId,
            currentCefrLevel = timeline.currentCefrLevel,
            skillSummaries = timeline.skillSummaries,
            entries = timeline.entries.map(::toResponse),
        )
}
