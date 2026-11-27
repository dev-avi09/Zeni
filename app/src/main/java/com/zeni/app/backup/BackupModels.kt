package com.zeni.app.backup

import com.zeni.app.domain.model.TransactionType

/** Version of the manual JSON backup format. Increment only with an explicit migration. */
const val BACKUP_FORMAT_VERSION: Int = 1

data class BackupCategory(
    val id: Long,
    val name: String,
    val icon: String,
    val type: TransactionType,
    val isDefault: Boolean,
    val isArchived: Boolean,
)

data class BackupBudget(
    val id: Long,
    val categoryId: Long,
    val amount: Long,
    val month: Int,
    val year: Int,
)

data class BackupTransaction(
    val id: Long,
    val amount: Long,
    val type: TransactionType,
    val categoryId: Long,
    val description: String,
    val date: Long,
    val paymentMethod: String,
    val createdAt: Long,
    val updatedAt: Long,
)

data class BackupData(
    val categories: List<BackupCategory>,
    val budgets: List<BackupBudget>,
    val transactions: List<BackupTransaction>,
)

/** Locally stored settings included in a backup. Null opening balance is intentional. */
data class BackupPreferences(
    val openingBalancePaise: Long?,
)

data class ZeniBackup(
    val formatVersion: Int,
    val exportedAtMillis: Long,
    val preferences: BackupPreferences,
    val data: BackupData,
)

data class BackupSummary(
    val formatVersion: Int,
    val exportedAtMillis: Long,
    val categoryCount: Int,
    val budgetCount: Int,
    val transactionCount: Int,
    val openingBalancePaise: Long?,
) {
    companion object {
        fun from(backup: ZeniBackup): BackupSummary = BackupSummary(
            formatVersion = backup.formatVersion,
            exportedAtMillis = backup.exportedAtMillis,
            categoryCount = backup.data.categories.size,
            budgetCount = backup.data.budgets.size,
            transactionCount = backup.data.transactions.size,
            openingBalancePaise = backup.preferences.openingBalancePaise,
        )
    }
}
