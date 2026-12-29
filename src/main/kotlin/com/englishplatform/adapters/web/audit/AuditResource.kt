package com.englishplatform.adapters.web.audit

import com.englishplatform.application.portal.QueryAuditLogsUseCase
import com.englishplatform.domain.audit.AuditAction
import com.englishplatform.domain.audit.AuditLogEntry
import jakarta.ws.rs.DefaultValue
import jakarta.ws.rs.GET
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType

@Path("/api/v1/audit/logs")
@Produces(MediaType.APPLICATION_JSON)
class AuditResource(
    private val queryAuditLogsUseCase: QueryAuditLogsUseCase,
) {
    @GET
    fun recent(
        @QueryParam("action") action: AuditAction?,
        @QueryParam("limit") @DefaultValue("50") limit: Int,
    ): List<AuditLogEntry> = queryAuditLogsUseCase.recent(action, limit)

    @GET
    @Path("/entities/{entityId}")
    fun byEntity(@PathParam("entityId") entityId: String): List<AuditLogEntry> =
        queryAuditLogsUseCase.byEntity(entityId)
}
