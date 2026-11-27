package com.zeni.app

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zeni.app.backup.BackupBudget
import com.zeni.app.backup.BackupCategory
import com.zeni.app.backup.BackupTransaction
import com.zeni.app.backup.RestorableData
import com.zeni.app.backup.RoomRestorationDestination
import com.zeni.app.data.local.database.ZeniDatabase
import com.zeni.app.domain.model.TransactionType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class RestoreDatabaseTest {

    private lateinit var db: ZeniDatabase
    private lateinit var destination: RoomRestorationDestination

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ZeniDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        destination = RoomRestorationDestination(db)
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    @Test
    fun restoreDestination_atomicallyRestoresRelationshipsAndBudgets() = runTest {
        db.categoryDao().insert(
            com.zeni.app.data.local.entity.CategoryEntity(
                id = 1L,
                name = "Old category",
                icon = "wallet",
                type = TransactionType.EXPENSE,
            ),
        )

        destination.replaceAll(
            RestorableData(
                categories = listOf(
                    category(id = 10L, name = "Salary", type = TransactionType.INCOME),
                    category(id = 20L, name = "Food", type = TransactionType.EXPENSE),
                ),
                budgets = listOf(
                    BackupBudget(
                        id = 30L,
                        categoryId = 20L,
                        amount = 5_000L,
                        month = 11,
                        year = 2026,
                    ),
                ),
                transactions = listOf(
                    transaction(id = 40L, categoryId = 20L, description = "Lunch"),
                ),
            ),
        )

        assertEquals(2, db.categoryDao().getAll().size)
        assertEquals(1, db.budgetDao().getAll().size)
        assertEquals(1, db.transactionDao().getAll().size)

        assertNotNull(db.transactionDao().getTransactionWithCategory(40L))
        assertEquals(20L, db.transactionDao().getById(40L)?.categoryId)
        assertEquals(5_000L, db.budgetDao().getForCategory(20L, 11, 2026)?.amount)
        assertTrue(db.categoryDao().getById(1L) == null)
    }

    @Test
    fun restoreDestination_failedRestoreRollsBackEveryChange() = runTest {
        db.categoryDao().insert(
            com.zeni.app.data.local.entity.CategoryEntity(
                id = 1L,
                name = "Old category",
                icon = "wallet",
                type = TransactionType.EXPENSE,
            ),
        )
        db.transactionDao().insert(
            com.zeni.app.data.local.entity.TransactionEntity(
                id = 2L,
                amount = 1_000L,
                type = TransactionType.EXPENSE,
                categoryId = 1L,
                description = "Old transaction",
                date = 1_000L,
                paymentMethod = "Cash",
                createdAt = 100L,
                updatedAt = 100L,
            ),
        )
        db.budgetDao().insert(
            com.zeni.app.data.local.entity.BudgetEntity(
                id = 3L,
                categoryId = 1L,
                amount = 9_999L,
                month = 10,
                year = 2026,
            ),
        )

        assertFailsWith<SQLiteConstraintException> {
            destination.replaceAll(
                RestorableData(
                    categories = listOf(category(id = 10L, name = "Replacement")),
                    budgets = emptyList(),
                    transactions = listOf(
                        transaction(id = 20L, categoryId = 999L, description = "Broken reference"),
                    ),
                ),
            )
        }

        assertEquals(1, db.categoryDao().getAll().size)
        assertEquals(1, db.budgetDao().getAll().size)
        assertEquals(1, db.transactionDao().getAll().size)

        assertNotNull(db.categoryDao().getById(1L))
        assertEquals("Old category", db.categoryDao().getById(1L)?.name)
        assertEquals("Old transaction", db.transactionDao().getById(2L)?.description)
        assertEquals(9_999L, db.budgetDao().getById(3L)?.amount)
    }

    private fun category(
        id: Long,
        name: String,
        type: TransactionType = TransactionType.EXPENSE,
    ) = BackupCategory(
        id = id,
        name = name,
        icon = "wallet",
        type = type,
        isDefault = false,
        isArchived = false,
    )

    private fun transaction(
        id: Long,
        categoryId: Long,
        description: String,
    ) = BackupTransaction(
        id = id,
        amount = 1_000L,
        type = TransactionType.EXPENSE,
        categoryId = categoryId,
        description = description,
        date = 1_000L,
        paymentMethod = "Cash",
        createdAt = 100L,
        updatedAt = 100L,
    )
}
