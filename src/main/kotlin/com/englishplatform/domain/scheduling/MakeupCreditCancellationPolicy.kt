package com.englishplatform.domain.scheduling

import java.time.Duration
import java.time.Instant

class MakeupCreditCancellationPolicy(
    private val noticeHours: Long,
    private val makeupExpiryDays: Long,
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
                refundCredit = false,
                grantMakeupCredit = true,
                makeupExpiryDays = makeupExpiryDays,
            )
            forceOverride -> CancellationDecision(
                resultingStatus = LessonStatus.CANCELLED_ON_TIME,
                lateCancellation = true,
                outOfPolicyOverride = true,
                refundCredit = false,
                grantMakeupCredit = true,
                makeupExpiryDays = makeupExpiryDays,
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
