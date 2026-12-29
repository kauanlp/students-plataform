package com.englishplatform.domain.student

enum class StudentStatus {
    ACTIVE,
    PAUSED,
    ENDED;

    fun canTransitionTo(target: StudentStatus): Boolean = when (this) {
        ACTIVE -> target == PAUSED || target == ENDED
        PAUSED -> target == ACTIVE || target == ENDED
        ENDED -> false
    }
}
