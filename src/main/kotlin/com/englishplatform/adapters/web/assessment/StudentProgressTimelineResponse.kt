package com.englishplatform.adapters.web.assessment

import com.englishplatform.domain.assessment.SkillProgressSummary
import com.englishplatform.domain.student.CefrLevel
import java.util.UUID

data class StudentProgressTimelineResponse(
    val studentId: UUID,
    val currentCefrLevel: CefrLevel,
    val skillSummaries: List<SkillProgressSummary>,
    val entries: List<SkillAssessmentResponse>,
)
