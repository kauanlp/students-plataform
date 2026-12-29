package com.englishplatform.domain.shared

import java.time.Duration
import java.time.Instant

data class TimeInterval(
    val start: Instant,
    val end: Instant,
) {
    init {
        require(end.isAfter(start)) {
            "Interval end ($end) must be strictly after start ($start)"
        }
    }

    fun durationMinutes(): Long = Duration.between(start, end).toMinutes()

    fun overlaps(other: TimeInterval): Boolean =
        start.isBefore(other.end) && other.start.isBefore(end)
}
