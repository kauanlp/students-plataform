package com.englishplatform.domain.shared

interface TransactionRunner {
    fun <T> inTransaction(block: () -> T): T
}
