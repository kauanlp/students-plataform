package com.englishplatform.domain.scheduling

enum class LessonStatus {
    SCHEDULED,
    COMPLETED,
    CANCELLED_ON_TIME,
    CANCELLED_LATE,
    NO_SHOW,
    RESCHEDULED;

    fun isActiveSlot(): Boolean = this == SCHEDULED

    fun canTransitionTo(target: LessonStatus): Boolean = when (this) {
        SCHEDULED -> target in setOf(COMPLETED, CANCELLED_ON_TIME, CANCELLED_LATE, NO_SHOW, RESCHEDULED)
        COMPLETED, CANCELLED_ON_TIME, CANCELLED_LATE, NO_SHOW, RESCHEDULED -> false
    }
}
