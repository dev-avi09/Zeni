package com.zeni.app.data.repository

import com.zeni.app.data.local.dao.TransactionDao
import com.zeni.app.data.local.entity.TransactionEntity
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TransactionRepositoryImpl(
    private val transactionDao: TransactionDao,
) : TransactionRepository {

    override suspend fun addTransaction(transaction: Transaction): Long =
        transactionDao.insert(transaction.toEntity())

    override suspend fun updateTransaction(transaction: Transaction) =
        transactionDao.update(transaction.toEntity())

    override suspend fun deleteTransaction(transaction: Transaction) =
        transactionDao.delete(transaction.toEntity())

    override suspend fun getTransaction(id: Long): Transaction? =
        transactionDao.getById(id)?.toDomain()

    override suspend fun getAllTransactions(): List<Transaction> =
        transactionDao.getAll().map { it.toDomain() }

    override suspend fun getTransactionsByType(type: TransactionType): List<Transaction> =
        transactionDao.getByType(type).map { it.toDomain() }

    override fun observeTransactions(): Flow<List<Transaction>> =
        transactionDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeTransactionsByType(type: TransactionType): Flow<List<Transaction>> =
        transactionDao.observeByType(type).map { entities -> entities.map { it.toDomain() } }

    override fun observeTransactionsByCategory(categoryId: Long): Flow<List<Transaction>> =
        transactionDao.observeByCategory(categoryId).map { entities -> entities.map { it.toDomain() } }

    override fun observeTransactionsBetween(startDate: Long, endDate: Long): Flow<List<Transaction>> =
        transactionDao.observeBetween(startDate, endDate).map { entities -> entities.map { it.toDomain() } }
}

private fun Transaction.toEntity() = TransactionEntity(
    id = id,
    amount = amount,
    type = type,
    categoryId = categoryId,
    description = description,
    date = date,
    paymentMethod = paymentMethod,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

private fun TransactionEntity.toDomain() = Transaction(
    id = id,
    amount = amount,
    type = type,
    categoryId = categoryId,
    description = description,
    date = date,
    paymentMethod = paymentMethod,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
