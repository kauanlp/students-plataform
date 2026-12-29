package com.englishplatform.adapters.web.common

import com.englishplatform.domain.shared.DateTimeConverter
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainResult
import jakarta.validation.ConstraintViolationException
import jakarta.ws.rs.core.Response
import jakarta.ws.rs.ext.ExceptionMapper
import jakarta.ws.rs.ext.Provider
import java.time.Instant
import java.time.ZoneId

data class ApiErrorResponse(
    val code: String,
    val message: String,
    val details: Map<String, String> = emptyMap(),
    val timestamp: Instant = Instant.now(),
)

object DomainErrorHttpMapper {
    fun toResponse(error: DomainError): Response {
        val statusCode = when (error) {
            is DomainError.NotFound -> Response.Status.NOT_FOUND.statusCode
            is DomainError.ValidationError -> Response.Status.BAD_REQUEST.statusCode
            is DomainError.Conflict -> Response.Status.CONFLICT.statusCode
            is DomainError.InvalidStateTransition -> Response.Status.CONFLICT.statusCode
            is DomainError.InsufficientCredits -> HTTP_UNPROCESSABLE_ENTITY
            is DomainError.RuleViolation -> HTTP_UNPROCESSABLE_ENTITY
            is DomainError.DuplicateOperation -> Response.Status.CONFLICT.statusCode
        }
        val details = when (error) {
            is DomainError.NotFound -> mapOf("entity" to error.entity, "identifier" to error.identifier)
            is DomainError.ValidationError -> mapOf("field" to error.field)
            is DomainError.InvalidStateTransition -> mapOf(
                "entity" to error.entity,
                "from" to error.fromState,
                "to" to error.toState,
            )
            is DomainError.InsufficientCredits -> mapOf(
                "studentId" to error.studentId,
                "required" to error.required.toString(),
                "available" to error.available.toString(),
            )
            is DomainError.RuleViolation -> mapOf("rule" to error.rule)
            is DomainError.DuplicateOperation -> mapOf("idempotencyKey" to error.idempotencyKey)
            is DomainError.Conflict -> emptyMap()
        }
        return Response.status(statusCode)
            .entity(ApiErrorResponse(code = error.code, message = error.message, details = details))
            .build()
    }

    private const val HTTP_UNPROCESSABLE_ENTITY = 422
}

fun <T, R> DomainResult<T>.toHttpResponse(
    successStatus: Response.Status = Response.Status.OK,
    mapper: (T) -> R,
): Response = when (this) {
    is DomainResult.Success -> Response.status(successStatus).entity(mapper(value)).build()
    is DomainResult.Failure -> DomainErrorHttpMapper.toResponse(error)
}

fun <T> DomainResult<T>.toHttpResponse(
    successStatus: Response.Status = Response.Status.OK,
): Response = toHttpResponse(successStatus) { it }

object TimezoneResolver {
    fun resolveOrFallback(requestedZone: String?, fallbackZone: String): DomainResult<ZoneId> {
        val raw = requestedZone?.takeIf { it.isNotBlank() } ?: fallbackZone
        return DateTimeConverter.parseZoneId(raw)
    }
}

object ActorResolver {
    const val DEFAULT_ACTOR = "teacher"
    fun resolve(actorHeader: String?): String =
        actorHeader?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_ACTOR
}

@Provider
class ConstraintViolationExceptionMapper : ExceptionMapper<ConstraintViolationException> {
    override fun toResponse(exception: ConstraintViolationException): Response {
        val details = exception.constraintViolations.associate { violation ->
            violation.propertyPath.toString() to violation.message
        }
        return Response.status(Response.Status.BAD_REQUEST)
            .entity(
                ApiErrorResponse(
                    code = "BEAN_VALIDATION_ERROR",
                    message = "Request validation failed",
                    details = details,
                ),
            )
            .build()
    }
}
