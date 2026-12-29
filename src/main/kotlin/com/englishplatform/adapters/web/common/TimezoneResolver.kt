package com.englishplatform.adapters.web.common

import com.englishplatform.domain.shared.DateTimeConverter
import com.englishplatform.domain.shared.DomainResult
import java.time.ZoneId

object TimezoneResolver {
    fun resolveOrFallback(requestedZone: String?, fallbackZone: String): DomainResult<ZoneId> {
        val raw = requestedZone?.takeIf { it.isNotBlank() } ?: fallbackZone
        return DateTimeConverter.parseZoneId(raw)
    }
}
