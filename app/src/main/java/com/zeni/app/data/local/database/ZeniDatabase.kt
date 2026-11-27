package com.zeni.app.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.zeni.app.data.local.converter.Converters
import com.zeni.app.data.local.dao.BudgetDao
import com.zeni.app.data.local.dao.CategoryDao
import com.zeni.app.data.local.dao.TransactionDao
import com.zeni.app.data.local.entity.BudgetEntity
import com.zeni.app.data.local.entity.CategoryEntity
import com.zeni.app.data.local.entity.TransactionEntity

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        BudgetEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class ZeniDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao

    companion object {
        const val VERSION = 2
        private const val DATABASE_NAME = "zeni.db"

        @Volatile
        private var INSTANCE: ZeniDatabase? = null

        private val SEED_CALLBACK = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                // Room runs this callback inside the creation transaction.
                DatabaseSeeder.seed(db)
            }
        }

        /**
         * Adds Pocket Money and aligns the default income labels with the income-source
         * picker. Category IDs are never changed, so historical transactions keep their
         * classification and restored backups remain usable.
         */
        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                renameDefaultIncomeCategory(db, from = "Gifts", to = "Gift")
                renameDefaultIncomeCategory(db, from = "Investments", to = "Investment")
                renameDefaultIncomeCategory(db, from = "Other Income", to = "Other")
                DatabaseSeeder.seed(db)
            }
        }

        private fun renameDefaultIncomeCategory(
            db: SupportSQLiteDatabase,
            from: String,
            to: String,
        ) {
            db.execSQL(
                """
                UPDATE categories
                SET name = '$to'
                WHERE name = '$from'
                  AND type = 'INCOME'
                  AND isDefault = 1
                  AND NOT EXISTS (
                      SELECT 1 FROM categories AS existing
                      WHERE existing.name = '$to' AND existing.type = 'INCOME'
                  )
                """.trimIndent(),
            )
        }

        fun getInstance(context: Context): ZeniDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ZeniDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addCallback(SEED_CALLBACK)
                    .addMigrations(MIGRATION_1_2)
                    // No fallbackToDestructiveMigration: future versions must migrate.
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
