package com.englishplatform.domain.scheduling

import com.englishplatform.domain.shared.DateTimeConverter
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.TimeInterval
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.student.LessonChannel
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.UUID

data class RecurrenceRule(
    val startDate: LocalDate,
    val dayOfWeek: DayOfWeek,
    val localTime: LocalTime,
    val timezone: ZoneId,
    val durationMinutes: Long,
    val occurrences: Int,
)

object LessonSessionFactory {
    fun createSingle(
        studentId: UUID,
        classGroupId: UUID?,
        contractId: UUID?,
        interval: TimeInterval,
        channel: LessonChannel,
        meetingUrl: String?,
        creditConsumed: Boolean,
        now: Instant,
        recurrenceSeriesId: UUID? = null,
    ): LessonSession = LessonSession(
        id = UUID.randomUUID(),
        studentId = studentId,
        classGroupId = classGroupId,
        contractId = contractId,
        interval = interval,
        channel = channel,
        meetingUrl = meetingUrl?.trim()?.takeIf { it.isNotEmpty() },
        status = LessonStatus.SCHEDULED,
        attendanceStatus = AttendanceStatus.PENDING,
        postLessonSummary = null,
        recurrenceSeriesId = recurrenceSeriesId,
        creditConsumed = creditConsumed,
        createdAt = now,
        updatedAt = now,
    )

    fun expandRecurring(
        studentId: UUID,
        classGroupId: UUID?,
        contractId: UUID?,
        channel: LessonChannel,
        meetingUrl: String?,
        rule: RecurrenceRule,
        creditConsumed: Boolean,
        now: Instant,
    ): DomainResult<List<LessonSession>> {
        if (rule.occurrences !in 1..52) {
            return DomainError.ValidationError("occurrences", "Recurring series must contain between 1 and 52 lessons").asFailure()
        }
        if (rule.durationMinutes !in 30L..180L) {
            return DomainError.ValidationError("durationMinutes", "Lesson duration must be between 30 and 180 minutes").asFailure()
        }
        val seriesId = UUID.randomUUID()
        val firstDate = rule.startDate.with(TemporalAdjusters.nextOrSame(rule.dayOfWeek))
        val sessions = (0 until rule.occurrences).map { weekOffset ->
            val occurrenceDate = firstDate.plusWeeks(weekOffset.toLong())
            val startUtc = DateTimeConverter.localToUtcInstant(occurrenceDate, rule.localTime, rule.timezone)
            val endUtc = startUtc.plusSeconds(rule.durationMinutes * 60L)
            createSingle(
                studentId = studentId,
                classGroupId = classGroupId,
                contractId = contractId,
                interval = TimeInterval(startUtc, endUtc),
                channel = channel,
                meetingUrl = meetingUrl,
                creditConsumed = creditConsumed,
                now = now,
                recurrenceSeriesId = seriesId,
            )
        }
        return sessions.asSuccess()
    }
}
