package com.englishplatform.adapters.web.common

import com.englishplatform.domain.shared.DomainResult
import jakarta.ws.rs.core.Response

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
