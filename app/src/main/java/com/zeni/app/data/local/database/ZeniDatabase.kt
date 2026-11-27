package com.zeni.app.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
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
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class ZeniDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao

    companion object {
        const val VERSION = 1
        private const val DATABASE_NAME = "zeni.db"

        @Volatile
        private var INSTANCE: ZeniDatabase? = null

        private val SEED_CALLBACK = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                // Room runs this callback inside the creation transaction.
                DatabaseSeeder.seed(db)
            }
        }

        fun getInstance(context: Context): ZeniDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ZeniDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addCallback(SEED_CALLBACK)
                    // No fallbackToDestructiveMigration: future versions must migrate.
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
