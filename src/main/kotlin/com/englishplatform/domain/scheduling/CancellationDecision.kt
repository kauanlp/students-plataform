package com.englishplatform.domain.scheduling

data class CancellationDecision(
    val resultingStatus: LessonStatus,
    val lateCancellation: Boolean,
    val outOfPolicyOverride: Boolean,
    val refundCredit: Boolean,
    val grantMakeupCredit: Boolean,
    val makeupExpiryDays: Long = 0L,
)
