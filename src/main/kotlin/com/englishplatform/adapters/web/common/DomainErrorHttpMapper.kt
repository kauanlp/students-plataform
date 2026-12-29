package com.englishplatform.adapters.web.common

import com.englishplatform.domain.shared.DomainError
import jakarta.ws.rs.core.Response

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
