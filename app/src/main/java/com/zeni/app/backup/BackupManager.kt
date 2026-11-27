package com.zeni.app.backup

import com.zeni.app.domain.repository.BudgetRepository
import com.zeni.app.domain.repository.CategoryRepository
import com.zeni.app.domain.repository.LastExportInfo
import com.zeni.app.domain.repository.TransactionRepository
import com.zeni.app.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first

/** Builds and writes a complete manual backup of all locally stored financial data. */
class BackupManager(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val budgetRepository: BudgetRepository,
    private val fileStorage: BackupFileStorage,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {

    suspend fun createBackup(): ZeniBackup {
        val categories = categoryRepository.getAllCategories().map { category ->
            BackupCategory(
                id = category.id,
                name = category.name,
                icon = category.icon,
                type = category.type,
                isDefault = category.isDefault,
                isArchived = category.isArchived,
            )
        }
        val budgets = budgetRepository.getAllBudgets().map { budget ->
            BackupBudget(
                id = budget.id,
                categoryId = budget.categoryId,
                amount = budget.amount,
                month = budget.month,
                year = budget.year,
            )
        }
        val transactions = transactionRepository.getAllTransactions().map { transaction ->
            BackupTransaction(
                id = transaction.id,
                amount = transaction.amount,
                type = transaction.type,
                categoryId = transaction.categoryId,
                description = transaction.description,
                date = transaction.date,
                paymentMethod = transaction.paymentMethod,
                createdAt = transaction.createdAt,
                updatedAt = transaction.updatedAt,
            )
        }

        return ZeniBackup(
            formatVersion = BACKUP_FORMAT_VERSION,
            exportedAtMillis = clock(),
            preferences = BackupPreferences(
                openingBalancePaise = userPreferencesRepository.openingBalancePaise.first(),
            ),
            data = BackupData(
                categories = categories,
                budgets = budgets,
                transactions = transactions,
            ),
        )
    }

    /** Writes the backup first, then records the successful export in preferences. */
    suspend fun exportTo(location: String): BackupSummary {
        val backup = createBackup()
        fileStorage.write(location, BackupJson.serialize(backup))

        val displayName = runCatching { fileStorage.displayName(location) }.getOrNull()
        userPreferencesRepository.setLastExportInfo(
            LastExportInfo(
                exportedAtMillis = backup.exportedAtMillis,
                displayName = displayName,
            ),
        )
        return BackupSummary.from(backup)
    }
}
