package com.englishplatform.domain.curriculum

import com.englishplatform.domain.student.CefrLevel
import java.util.UUID

interface MaterialRepository {
    fun save(material: Material): Material
    fun findById(id: UUID): Material?
    fun findByFilters(cefrLevel: CefrLevel? = null, type: MaterialType? = null): List<Material>
    fun findByIds(ids: Collection<UUID>): List<Material>
}
