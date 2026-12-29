package com.englishplatform.adapters.web.scheduling

data class CancelLessonRequest(
    val reason: String = "",
    val forceOutOfPolicyOverride: Boolean = false,
)
