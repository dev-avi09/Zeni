package com.zeni.app.data.local.database

import androidx.sqlite.db.SupportSQLiteDatabase
import com.zeni.app.domain.model.TransactionType

/**
 * Inserts the built-in category set once, when the database is created.
 *
 * The unique index on (name, type) plus INSERT OR IGNORE makes re-running the seeder
 * harmless, so no duplicate categories can be introduced on later opens.
 */
object DatabaseSeeder {

    private val DEFAULT_CATEGORIES: List<Triple<String, String, TransactionType>> = listOf(
        Triple("Salary", "wallet", TransactionType.INCOME),
        Triple("Freelance", "laptop", TransactionType.INCOME),
        Triple("Business", "briefcase", TransactionType.INCOME),
        Triple("Investments", "chart", TransactionType.INCOME),
        Triple("Gifts", "gift", TransactionType.INCOME),
        Triple("Other Income", "plus", TransactionType.INCOME),
        Triple("Food & Dining", "restaurant", TransactionType.EXPENSE),
        Triple("Groceries", "cart", TransactionType.EXPENSE),
        Triple("Transport", "bus", TransactionType.EXPENSE),
        Triple("Housing", "home", TransactionType.EXPENSE),
        Triple("Utilities", "bolt", TransactionType.EXPENSE),
        Triple("Healthcare", "health", TransactionType.EXPENSE),
        Triple("Shopping", "bag", TransactionType.EXPENSE),
        Triple("Entertainment", "play", TransactionType.EXPENSE),
        Triple("Education", "book", TransactionType.EXPENSE),
        Triple("Subscriptions", "repeat", TransactionType.EXPENSE),
        Triple("Travel", "plane", TransactionType.EXPENSE),
        Triple("Other Expense", "minus", TransactionType.EXPENSE),
    )

    fun seed(db: SupportSQLiteDatabase) {
        val statement = db.compileStatement(
            """
            INSERT OR IGNORE INTO categories (name, icon, type, isDefault, isArchived)
            VALUES (?, ?, ?, 1, 0)
            """.trimIndent(),
        )
        try {
            DEFAULT_CATEGORIES.forEach { (name, icon, type) ->
                statement.bindString(1, name)
                statement.bindString(2, icon)
                statement.bindString(3, type.name)
                statement.executeInsert()
                statement.clearBindings()
            }
        } finally {
            statement.close()
        }
    }
}
