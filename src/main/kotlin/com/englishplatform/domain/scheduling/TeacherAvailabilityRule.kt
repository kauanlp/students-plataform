package com.englishplatform.domain.scheduling

import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess

class TeacherAvailabilityRule(
    private val lessonRepository: LessonRepository,
) : SchedulingRule {
    override fun validate(context: SchedulingValidationContext): DomainResult<Unit> {
        for (i in context.intervals.indices) {
            val current = context.intervals[i]
            for (j in i + 1 until context.intervals.size) {
                if (current.overlaps(context.intervals[j])) {
                    return DomainError.Conflict(
                        message = "Requested slots overlap with each other: ${current.start}..${current.end}",
                        code = "TIME_SLOT_CONFLICT",
                    ).asFailure()
                }
            }
            val conflicts = lessonRepository.findConflictingActiveLessons(
                interval = current,
                excludeLessonId = context.excludeLessonId,
            )
            if (conflicts.isNotEmpty()) {
                return DomainError.Conflict(
                    message = "Time slot ${current.start}..${current.end} conflicts with existing lesson ${conflicts.first().id}",
                    code = "TIME_SLOT_CONFLICT",
                ).asFailure()
            }
        }
        return Unit.asSuccess()
    }
}
