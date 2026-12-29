package com.englishplatform.infrastructure.persistence.entity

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
import jakarta.persistence.OrderColumn
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "study_tracks")
class StudyTrackEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "title", nullable = false, length = 180)
    var title: String = "",

    @Enumerated(EnumType.STRING)
    @Column(name = "cefr_level", nullable = false, length = 4)
    var cefrLevel: CefrLevel = CefrLevel.A1,

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    var description: String = "",

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "study_track_topics", joinColumns = [JoinColumn(name = "track_id")])
    @OrderColumn(name = "topic_order")
    @Column(name = "topic_title", nullable = false, length = 200)
    var topics: MutableList<String> = mutableListOf(),

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,
)
