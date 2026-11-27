package com.zeni.app.domain.repository

import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {

    suspend fun addTransaction(transaction: Transaction): Long

    suspend fun updateTransaction(transaction: Transaction)

    suspend fun deleteTransaction(transaction: Transaction)

    suspend fun getTransaction(id: Long): Transaction?

    suspend fun getAllTransactions(): List<Transaction>

    suspend fun getTransactionsByType(type: TransactionType): List<Transaction>

    fun observeTransactions(): Flow<List<Transaction>>

    fun observeTransactionsByType(type: TransactionType): Flow<List<Transaction>>

    fun observeTransactionsByCategory(categoryId: Long): Flow<List<Transaction>>

    fun observeTransactionsBetween(startDate: Long, endDate: Long): Flow<List<Transaction>>
}
