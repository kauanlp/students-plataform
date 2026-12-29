package com.englishplatform.domain.curriculum

import com.englishplatform.domain.student.CefrLevel
import java.util.UUID

interface StudyTrackRepository {
    fun save(track: StudyTrack): StudyTrack
    fun findById(id: UUID): StudyTrack?
    fun findByLevel(cefrLevel: CefrLevel? = null): List<StudyTrack>
}

interface MaterialRepository {
    fun save(material: Material): Material
    fun findById(id: UUID): Material?
    fun findByFilters(cefrLevel: CefrLevel? = null, type: MaterialType? = null): List<Material>
    fun findByIds(ids: Collection<UUID>): List<Material>
}

interface LessonAssignmentRepository {
    fun save(assignment: LessonAssignment): LessonAssignment
    fun findById(id: UUID): LessonAssignment?
    fun findByStudentId(studentId: UUID): List<LessonAssignment>
}
