package com.englishplatform.domain.scheduling

import java.time.Duration
import java.time.Instant

class StandardAdvanceNoticePolicy(
    private val noticeHours: Long,
) : CancellationPolicy {

    override fun isWithinNoticeWindow(lessonStart: Instant, referenceTime: Instant): Boolean =
        Duration.between(referenceTime, lessonStart) >= Duration.ofHours(noticeHours)

    override fun evaluate(
        lesson: LessonSession,
        cancelledAt: Instant,
        forceOverride: Boolean,
    ): CancellationDecision {
        val onTime = isWithinNoticeWindow(lesson.interval.start, cancelledAt)
        return when {
            onTime -> CancellationDecision(
                resultingStatus = LessonStatus.CANCELLED_ON_TIME,
                lateCancellation = false,
                outOfPolicyOverride = false,
                refundCredit = lesson.creditConsumed,
                grantMakeupCredit = false,
            )
            forceOverride -> CancellationDecision(
                resultingStatus = LessonStatus.CANCELLED_ON_TIME,
                lateCancellation = true,
                outOfPolicyOverride = true,
                refundCredit = lesson.creditConsumed,
                grantMakeupCredit = false,
            )
            else -> CancellationDecision(
                resultingStatus = LessonStatus.CANCELLED_LATE,
                lateCancellation = true,
                outOfPolicyOverride = false,
                refundCredit = false,
                grantMakeupCredit = false,
            )
        }
    }
}
