package com.englishplatform.domain.scheduling

import java.time.Instant

interface CancellationPolicy {
    fun evaluate(
        lesson: LessonSession,
        cancelledAt: Instant,
        forceOverride: Boolean = false,
    ): CancellationDecision

    fun isWithinNoticeWindow(lessonStart: Instant, referenceTime: Instant): Boolean
}
