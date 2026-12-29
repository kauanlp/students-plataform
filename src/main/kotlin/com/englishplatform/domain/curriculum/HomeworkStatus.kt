package com.englishplatform.domain.curriculum

enum class HomeworkStatus {
    PENDING,
    SUBMITTED,
    REVIEWED;

    fun canTransitionTo(target: HomeworkStatus): Boolean = when (this) {
        PENDING -> target == SUBMITTED
        SUBMITTED -> target == REVIEWED
        REVIEWED -> false
    }
}
