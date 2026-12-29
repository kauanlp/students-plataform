package com.englishplatform.infrastructure.persistence.entity

import com.englishplatform.domain.student.CefrLevel
import com.englishplatform.domain.student.ContractStatus
import com.englishplatform.domain.student.ContractType
import com.englishplatform.domain.student.LearningGoal
import com.englishplatform.domain.student.LessonChannel
import com.englishplatform.domain.student.StudentStatus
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
import jakarta.persistence.Version
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "students")
class StudentEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "full_name", nullable = false, length = 160)
    var fullName: String = "",

    @Column(name = "email", nullable = false, unique = true, length = 255)
    var email: String = "",

    @Column(name = "phone", length = 40)
    var phone: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "cefr_level", nullable = false, length = 4)
    var cefrLevel: CefrLevel = CefrLevel.A1,

    @Enumerated(EnumType.STRING)
    @Column(name = "learning_goal", nullable = false, length = 32)
    var learningGoal: LearningGoal = LearningGoal.CONVERSATION,

    @Column(name = "timezone", nullable = false, length = 64)
    var timezone: String = "UTC",

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_channel", nullable = false, length = 32)
    var preferredChannel: LessonChannel = LessonChannel.MEET,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    var status: StudentStatus = StudentStatus.ACTIVE,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.EPOCH,
)

@Entity
@Table(name = "student_notes")
class StudentNoteEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "student_id", nullable = false)
    var studentId: UUID = UUID.randomUUID(),

    @Column(name = "author", nullable = false, length = 120)
    var author: String = "",

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    var content: String = "",

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,
)

@Entity
@Table(name = "enrollment_contracts")
class EnrollmentContractEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "student_id", nullable = false)
    var studentId: UUID = UUID.randomUUID(),

    @Enumerated(EnumType.STRING)
    @Column(name = "contract_type", nullable = false, length = 32)
    var contractType: ContractType = ContractType.CREDIT_PACKAGE,

    @Column(name = "total_credits", nullable = false)
    var totalCredits: Int = 0,

    @Column(name = "remaining_credits", nullable = false)
    var remainingCredits: Int = 0,

    @Column(name = "price_minor_units", nullable = false)
    var priceMinorUnits: Long = 0L,

    @Column(name = "currency", nullable = false, length = 3)
    var currency: String = "BRL",

    @Column(name = "billing_day_of_month")
    var billingDayOfMonth: Int? = null,

    @Column(name = "valid_from", nullable = false)
    var validFrom: Instant = Instant.EPOCH,

    @Column(name = "valid_until")
    var validUntil: Instant? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    var status: ContractStatus = ContractStatus.ACTIVE,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.EPOCH,

    @Version
    @Column(name = "version", nullable = false)
    var version: Long = 0L,
)

@Entity
@Table(name = "class_groups")
class ClassGroupEntity(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "name", nullable = false, length = 160)
    var name: String = "",

    @Enumerated(EnumType.STRING)
    @Column(name = "cefr_level", nullable = false, length = 4)
    var cefrLevel: CefrLevel = CefrLevel.A1,

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 32)
    var channel: LessonChannel = LessonChannel.MEET,

    @Column(name = "max_students", nullable = false)
    var maxStudents: Int = 4,

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
        name = "class_group_members",
        joinColumns = [JoinColumn(name = "group_id")],
    )
    @Column(name = "student_id", nullable = false)
    var memberStudentIds: MutableSet<UUID> = mutableSetOf(),

    @Column(name = "active", nullable = false)
    var active: Boolean = true,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.EPOCH,
)
