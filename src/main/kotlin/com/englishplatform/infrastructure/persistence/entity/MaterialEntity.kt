package com.englishplatform.infrastructure.persistence.entity

import com.englishplatform.domain.curriculum.MaterialType
import com.englishplatform.domain.student.CefrLevel
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "materials")
class MaterialEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "title", nullable = false, length = 200)
    var title: String = "",

    @Enumerated(EnumType.STRING)
    @Column(name = "material_type", nullable = false, length = 32)
    var materialType: MaterialType = MaterialType.LINK,

    @Column(name = "resource_url", nullable = false, length = 512)
    var resourceUrl: String = "",

    @Enumerated(EnumType.STRING)
    @Column(name = "cefr_level", nullable = false, length = 4)
    var cefrLevel: CefrLevel = CefrLevel.A1,

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "material_tags", joinColumns = [JoinColumn(name = "material_id")])
    @Column(name = "tag", nullable = false, length = 64)
    var tags: MutableSet<String> = mutableSetOf(),

    @Column(name = "description", columnDefinition = "TEXT")
    var description: String? = null,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,
)
