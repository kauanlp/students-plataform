package com.englishplatform.adapters.web.common

import jakarta.validation.ConstraintViolationException
import jakarta.ws.rs.core.Response
import jakarta.ws.rs.ext.ExceptionMapper
import jakarta.ws.rs.ext.Provider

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
