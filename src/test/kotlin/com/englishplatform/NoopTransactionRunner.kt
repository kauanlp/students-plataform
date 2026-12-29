package com.englishplatform

import com.englishplatform.domain.shared.TransactionRunner

object NoopTransactionRunner : TransactionRunner {
    override fun <T> inTransaction(block: () -> T): T = block()
}
