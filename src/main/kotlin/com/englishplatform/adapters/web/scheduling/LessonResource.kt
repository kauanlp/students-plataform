package com.englishplatform.adapters.web.scheduling

import com.englishplatform.adapters.web.common.ActorResolver
import com.englishplatform.adapters.web.common.TimezoneResolver
import com.englishplatform.adapters.web.common.toHttpResponse
import com.englishplatform.application.scheduling.CancelLessonCommand
import com.englishplatform.application.scheduling.CancelLessonUseCase
import com.englishplatform.application.scheduling.QueryLessonsUseCase
import com.englishplatform.application.scheduling.RecordAttendanceCommand
import com.englishplatform.application.scheduling.RecordAttendanceUseCase
import com.englishplatform.application.scheduling.RescheduleLessonCommand
import com.englishplatform.application.scheduling.RescheduleLessonUseCase
import com.englishplatform.application.scheduling.ScheduleLessonUseCase
import com.englishplatform.application.scheduling.ScheduleRecurringLessonsCommand
import com.englishplatform.application.scheduling.ScheduleSingleLessonCommand
import com.englishplatform.domain.scheduling.LessonSession
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.shared.map
import com.englishplatform.infrastructure.config.PlatformConfig
import jakarta.validation.Valid
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.GET
import jakarta.ws.rs.HeaderParam
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import java.time.Instant
import java.util.UUID

@Path("/api/v1/lessons")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
class LessonResource(
    private val scheduleLessonUseCase: ScheduleLessonUseCase,
    private val rescheduleLessonUseCase: RescheduleLessonUseCase,
    private val cancelLessonUseCase: CancelLessonUseCase,
    private val recordAttendanceUseCase: RecordAttendanceUseCase,
    private val queryLessonsUseCase: QueryLessonsUseCase,
    private val config: PlatformConfig,
) {
    @POST
    fun scheduleSingle(
        @Valid request: ScheduleSingleLessonRequest,
        @HeaderParam("X-Timezone") timezoneHeader: String?,
        @HeaderParam("X-Actor") actorHeader: String?,
    ): Response = respondLesson(timezoneHeader, Response.Status.CREATED) {
        scheduleLessonUseCase.scheduleSingle(
            ScheduleSingleLessonCommand(
                studentId = request.studentId,
                contractId = request.contractId,
                classGroupId = request.classGroupId,
                startUtc = request.startUtc,
                durationMinutes = request.durationMinutes,
                channel = request.channel,
                meetingUrl = request.meetingUrl,
                actor = ActorResolver.resolve(actorHeader),
            ),
        )
    }

    @POST
    @Path("/recurring")
    fun scheduleRecurring(
        @Valid request: ScheduleRecurringLessonsRequest,
        @HeaderParam("X-Timezone") timezoneHeader: String?,
        @HeaderParam("X-Actor") actorHeader: String?,
    ): Response =
        TimezoneResolver.resolveOrFallback(timezoneHeader, config.teacherTimezone()).flatMap { zone ->
            scheduleLessonUseCase.scheduleRecurring(
                ScheduleRecurringLessonsCommand(
                    studentId = request.studentId,
                    contractId = request.contractId,
                    classGroupId = request.classGroupId,
                    startDate = request.startDate,
                    dayOfWeek = request.dayOfWeek,
                    localTime = request.localTime,
                    timezone = request.timezone,
                    durationMinutes = request.durationMinutes,
                    occurrences = request.occurrences,
                    channel = request.channel,
                    meetingUrl = request.meetingUrl,
                    actor = ActorResolver.resolve(actorHeader),
                ),
            ).map { lessons -> lessons.map { SchedulingWebMapper.toResponse(it, zone) } }
        }.toHttpResponse(Response.Status.CREATED)

    @POST
    @Path("/{id}/reschedule")
    fun reschedule(
        @PathParam("id") id: UUID,
        @Valid request: RescheduleLessonRequest,
        @HeaderParam("X-Timezone") timezoneHeader: String?,
        @HeaderParam("X-Actor") actorHeader: String?,
    ): Response = respondLesson(timezoneHeader, Response.Status.OK) {
        rescheduleLessonUseCase.execute(
            RescheduleLessonCommand(
                lessonId = id,
                newStartUtc = request.newStartUtc,
                newDurationMinutes = request.newDurationMinutes,
                reason = request.reason,
                forceOutOfPolicyOverride = request.forceOutOfPolicyOverride,
                actor = ActorResolver.resolve(actorHeader),
            ),
        )
    }

    @POST
    @Path("/{id}/cancel")
    fun cancel(
        @PathParam("id") id: UUID,
        request: CancelLessonRequest?,
        @HeaderParam("X-Timezone") timezoneHeader: String?,
        @HeaderParam("X-Actor") actorHeader: String?,
    ): Response {
        val body = request ?: CancelLessonRequest()
        return respondLesson(timezoneHeader, Response.Status.OK) {
            cancelLessonUseCase.execute(
                CancelLessonCommand(
                    lessonId = id,
                    reason = body.reason,
                    forceOutOfPolicyOverride = body.forceOutOfPolicyOverride,
                    actor = ActorResolver.resolve(actorHeader),
                ),
            )
        }
    }

    @POST
    @Path("/{id}/attendance")
    fun recordAttendance(
        @PathParam("id") id: UUID,
        @Valid request: RecordAttendanceRequest,
        @HeaderParam("X-Timezone") timezoneHeader: String?,
    ): Response = respondLesson(timezoneHeader, Response.Status.OK) {
        recordAttendanceUseCase.execute(
            RecordAttendanceCommand(
                lessonId = id,
                attendanceStatus = request.attendanceStatus,
                postLessonSummary = request.postLessonSummary,
            ),
        )
    }

    @GET
    fun agenda(
        @QueryParam("from") from: Instant?,
        @QueryParam("to") to: Instant?,
        @QueryParam("studentId") studentId: UUID?,
        @HeaderParam("X-Timezone") timezoneHeader: String?,
    ): Response =
        TimezoneResolver.resolveOrFallback(timezoneHeader, config.teacherTimezone()).toHttpResponse { zone ->
            val lessons = when {
                studentId != null -> queryLessonsUseCase.byStudent(studentId)
                from != null && to != null -> queryLessonsUseCase.agenda(from, to)
                else -> emptyList()
            }
            lessons.map { SchedulingWebMapper.toResponse(it, zone) }
        }

    private inline fun respondLesson(
        timezoneHeader: String?,
        status: Response.Status,
        action: () -> DomainResult<LessonSession>,
    ): Response = TimezoneResolver.resolveOrFallback(timezoneHeader, config.teacherTimezone())
        .flatMap { zone -> action().map { SchedulingWebMapper.toResponse(it, zone) } }
        .toHttpResponse(status)
}
