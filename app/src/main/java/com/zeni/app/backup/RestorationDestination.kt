package com.zeni.app.backup

import androidx.room.withTransaction
import com.zeni.app.data.local.database.ZeniDatabase
import com.zeni.app.data.local.entity.BudgetEntity
import com.zeni.app.data.local.entity.CategoryEntity
import com.zeni.app.data.local.entity.TransactionEntity

data class RestorableData(
    val categories: List<BackupCategory>,
    val budgets: List<BackupBudget>,
    val transactions: List<BackupTransaction>,
)

fun ZeniBackup.toRestorableData(): RestorableData = RestorableData(
    categories = data.categories,
    budgets = data.budgets,
    transactions = data.transactions,
)

/**
 * Atomic replacement boundary for restore. Implementations must either replace every
 * financial row or leave the previous data untouched.
 */
interface RestorationDestination {

    suspend fun snapshot(): RestorableData

    suspend fun replaceAll(data: RestorableData)
}

/** Room-backed destination using Room's suspend transaction support. */
class RoomRestorationDestination(
    private val database: ZeniDatabase,
) : RestorationDestination {

    override suspend fun snapshot(): RestorableData = RestorableData(
        categories = database.categoryDao().getAll().map { it.toBackup() },
        budgets = database.budgetDao().getAll().map { it.toBackup() },
        transactions = database.transactionDao().getAll().map { it.toBackup() },
    )

    /**
     * Children are deleted before parents so foreign-key RESTRICT on transactions is
     * respected, then inserted parent-first. Any failure rolls the whole transaction back.
     */
    override suspend fun replaceAll(data: RestorableData) {
        val categories = data.categories.map { it.toEntity() }
        val budgets = data.budgets.map { it.toEntity() }
        val transactions = data.transactions.map { it.toEntity() }

        database.withTransaction {
            database.transactionDao().deleteAll()
            database.budgetDao().deleteAll()
            database.categoryDao().deleteAll()
            database.categoryDao().insertAll(categories)
            database.budgetDao().insertAll(budgets)
            database.transactionDao().insertAll(transactions)
        }
    }

    private fun CategoryEntity.toBackup() = BackupCategory(
        id = id,
        name = name,
        icon = icon,
        type = type,
        isDefault = isDefault,
        isArchived = isArchived,
    )

    private fun BudgetEntity.toBackup() = BackupBudget(
        id = id,
        categoryId = categoryId,
        amount = amount,
        month = month,
        year = year,
    )

    private fun TransactionEntity.toBackup() = BackupTransaction(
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

    private fun BackupCategory.toEntity() = CategoryEntity(
        id = id,
        name = name,
        icon = icon,
        type = type,
        isDefault = isDefault,
        isArchived = isArchived,
    )

    private fun BackupBudget.toEntity() = BudgetEntity(
        id = id,
        categoryId = categoryId,
        amount = amount,
        month = month,
        year = year,
    )

    private fun BackupTransaction.toEntity() = TransactionEntity(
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
}
