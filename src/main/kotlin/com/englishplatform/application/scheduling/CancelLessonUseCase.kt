package com.englishplatform.application.scheduling

import com.englishplatform.domain.scheduling.CancellationPolicy
import com.englishplatform.domain.scheduling.LessonRepository
import com.englishplatform.domain.scheduling.LessonSession
import com.englishplatform.domain.shared.ClockPort
import com.englishplatform.domain.shared.CreditBalanceAdjustedEvent
import com.englishplatform.domain.shared.DomainError
import com.englishplatform.domain.shared.DomainEventPublisher
import com.englishplatform.domain.shared.DomainResult
import com.englishplatform.domain.shared.LessonCancelledEvent
import com.englishplatform.domain.shared.TransactionRunner
import com.englishplatform.domain.shared.asFailure
import com.englishplatform.domain.shared.asSuccess
import com.englishplatform.domain.shared.flatMap
import com.englishplatform.domain.student.ContractCreationSpec
import com.englishplatform.domain.student.ContractFactory
import com.englishplatform.domain.student.ContractRepository
import java.time.temporal.ChronoUnit

class CancelLessonUseCase(
    private val lessonRepository: LessonRepository,
    private val contractRepository: ContractRepository,
    private val cancellationPolicy: CancellationPolicy,
    private val clock: ClockPort,
    private val transactionRunner: TransactionRunner,
    private val eventPublisher: DomainEventPublisher,
) {
    fun execute(command: CancelLessonCommand): DomainResult<LessonSession> =
        transactionRunner.inTransaction {
            val now = clock.now()
            val lesson = lessonRepository.findById(command.lessonId)
                ?: return@inTransaction DomainError.NotFound("LessonSession", command.lessonId.toString()).asFailure()
            val decision = cancellationPolicy.evaluate(
                lesson = lesson,
                cancelledAt = now,
                forceOverride = command.forceOutOfPolicyOverride,
            )
            if (decision.outOfPolicyOverride && command.reason.isBlank()) {
                return@inTransaction DomainError.ValidationError(
                    field = "reason",
                    message = "A reason is mandatory for out-of-policy cancellation override",
                ).asFailure()
            }

            lesson.markCancelled(decision.resultingStatus, now).flatMap { cancelled ->
                val saved = lessonRepository.save(cancelled)
                if (decision.refundCredit && lesson.contractId != null) {
                    val contract = contractRepository.findById(lesson.contractId)
                    if (contract != null && contract.hasCreditTracking()) {
                        contract.adjustCredits(+1, now).getOrNull()?.let { refunded ->
                            val savedContract = contractRepository.save(refunded)
                            eventPublisher.publish(
                                CreditBalanceAdjustedEvent(
                                    contractId = savedContract.id,
                                    studentId = savedContract.studentId,
                                    delta = +1,
                                    balanceAfter = savedContract.remainingCredits,
                                    reason = "CANCEL_REFUND",
                                    actor = command.actor,
                                    occurredAt = now,
                                ),
                            )
                        }
                    }
                }
                if (decision.grantMakeupCredit) {
                    val makeupSpec = ContractCreationSpec.MakeupCredit(
                        studentId = lesson.studentId,
                        credits = 1,
                        validFrom = now,
                        validUntil = now.plus(decision.makeupExpiryDays, ChronoUnit.DAYS),
                    )
                    ContractFactory.create(makeupSpec, now).getOrNull()?.let { makeup ->
                        val savedMakeup = contractRepository.save(makeup)
                        eventPublisher.publish(
                            CreditBalanceAdjustedEvent(
                                contractId = savedMakeup.id,
                                studentId = savedMakeup.studentId,
                                delta = +1,
                                balanceAfter = savedMakeup.remainingCredits,
                                reason = "MAKEUP_GRANT",
                                actor = command.actor,
                                occurredAt = now,
                            ),
                        )
                    }
                }
                eventPublisher.publish(
                    LessonCancelledEvent(
                        lessonId = saved.id,
                        studentId = saved.studentId,
                        lateCancellation = decision.lateCancellation,
                        outOfPolicyOverride = decision.outOfPolicyOverride,
                        creditRefunded = decision.refundCredit,
                        makeupCreditGranted = decision.grantMakeupCredit,
                        reason = command.reason.ifBlank { "Cancelled" },
                        actor = command.actor,
                        occurredAt = now,
                    ),
                )
                saved.asSuccess()
            }
        }
}
