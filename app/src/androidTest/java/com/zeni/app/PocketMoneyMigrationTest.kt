package com.zeni.app

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zeni.app.data.local.database.ZeniDatabase
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class PocketMoneyMigrationTest {

    private lateinit var openHelper: SupportSQLiteOpenHelper

    @After
    fun tearDown() {
        if (::openHelper.isInitialized) openHelper.close()
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(TEST_DB)
        File(context.cacheDir, "$TEST_DB-journal").delete()
    }

    @Test
    fun migrate1To2AddsPocketMoneyAndKeepsExistingCategoryIds() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        openHelper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(TEST_DB)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) = createSchema(db)
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )

        val db = openHelper.writableDatabase
        db.execSQL(
            "INSERT INTO categories (id, name, icon, type, isDefault, isArchived) " +
                "VALUES (1, 'Gifts', 'gift', 'INCOME', 1, 0)",
        )
        db.execSQL(
            "INSERT INTO categories (id, name, icon, type, isDefault, isArchived) " +
                "VALUES (2, 'Salary', 'wallet', 'INCOME', 1, 0)",
        )
        db.execSQL(
            "INSERT INTO transactions (id, amount, type, categoryId, description, date, " +
                "paymentMethod, createdAt, updatedAt) " +
                "VALUES (1, 10000, 'INCOME', 1, 'Birthday gift', 1000, 'Cash', 1000, 1000)",
        )

        ZeniDatabase.MIGRATION_1_2.migrate(db)

        val pocketMoneyId = db.query(
            "SELECT id FROM categories WHERE name = 'Pocket Money' AND type = 'INCOME'",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst(), "Pocket Money should be seeded by the migration")
            cursor.getLong(0)
        }
        assertTrue(pocketMoneyId > 0L)

        db.query("SELECT name FROM categories WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Gift", cursor.getString(0))
        }

        db.query("SELECT categoryId FROM transactions WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1L, cursor.getLong(0))
        }

        db.query(
            "SELECT COUNT(*) FROM categories WHERE name = 'Pocket Money' AND type = 'INCOME'",
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
    }

    private fun createSchema(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS categories (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "name TEXT NOT NULL, icon TEXT NOT NULL, type TEXT NOT NULL, " +
                "isDefault INTEGER NOT NULL, isArchived INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS transactions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "amount INTEGER NOT NULL, type TEXT NOT NULL, categoryId INTEGER NOT NULL, " +
                "description TEXT NOT NULL, date INTEGER NOT NULL, " +
                "paymentMethod TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, " +
                "FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE CASCADE)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS budgets (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "categoryId INTEGER NOT NULL, amount INTEGER NOT NULL, " +
                "month INTEGER NOT NULL, year INTEGER NOT NULL, " +
                "FOREIGN KEY(categoryId) REFERENCES categories(id) ON DELETE CASCADE)",
        )
    }

    private companion object {
        const val TEST_DB = "pocket-money-migration-test.db"
    }
}
