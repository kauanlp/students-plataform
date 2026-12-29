package com.englishplatform.infrastructure.config

import com.englishplatform.domain.shared.TransactionRunner
import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional

@ApplicationScoped
class QuarkusTransactionRunner : TransactionRunner {
    @Transactional
    override fun <T> inTransaction(block: () -> T): T = block()
}
