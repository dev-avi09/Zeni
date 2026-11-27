package com.zeni.app

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zeni.app.data.local.database.DatabaseSeeder
import com.zeni.app.data.local.database.ZeniDatabase
import com.zeni.app.data.local.entity.BudgetEntity
import com.zeni.app.data.local.entity.CategoryEntity
import com.zeni.app.data.local.entity.TransactionEntity
import com.zeni.app.domain.model.TransactionType
import kotlinx.coroutines.flow.first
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
class DatabaseTest {

    private lateinit var db: ZeniDatabase

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ZeniDatabase::class.java)
            .allowMainThreadQueries()
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    DatabaseSeeder.seed(db)
                }
            })
            .build()
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    @Test
    fun entityPersistence_roundTripsAllTransactionFields() = runTest {
        val category = firstCategory(TransactionType.EXPENSE)
        val entity = transaction(category.id, amount = 12_345L, description = "Lunch")

        val id = db.transactionDao().insert(entity)
        val saved = db.transactionDao().getById(id)

        assertNotNull(saved)
        assertEquals(id, saved.id)
        assertEquals(12_345L, saved.amount)
        assertEquals(TransactionType.EXPENSE, saved.type)
        assertEquals(category.id, saved.categoryId)
        assertEquals("Lunch", saved.description)
        assertEquals(1_000L, saved.date)
        assertEquals("CASH", saved.paymentMethod)
        assertEquals(100L, saved.createdAt)
        assertEquals(100L, saved.updatedAt)
    }

    @Test
    fun transactionInsertionAndRetrieval_doesNotCountIncomeAsExpenses() = runTest {
        val incomeCategory = firstCategory(TransactionType.INCOME)
        val expenseCategory = firstCategory(TransactionType.EXPENSE)

        db.transactionDao().insert(transaction(incomeCategory.id, amount = 50_000L, type = TransactionType.INCOME))
        db.transactionDao().insert(transaction(expenseCategory.id, amount = 1_250L, type = TransactionType.EXPENSE))

        val incomes = db.transactionDao().getByType(TransactionType.INCOME)
        assertEquals(1, incomes.size)
        assertEquals(50_000L, incomes.single().amount)

        val observedExpenses = db.transactionDao().observeByType(TransactionType.EXPENSE).first()
        assertEquals(1, observedExpenses.size)
        assertTrue(observedExpenses.all { it.type == TransactionType.EXPENSE })

        assertEquals(2, db.transactionDao().observeAll().first().size)
    }

    @Test
    fun categoryRetrieval_returnsSeededIncomeAndExpenseCategoriesWithoutDuplicates() = runTest {
        val income = db.categoryDao().getByType(TransactionType.INCOME)
        val expenses = db.categoryDao().getByType(TransactionType.EXPENSE)

        assertTrue(income.isNotEmpty())
        assertTrue(expenses.isNotEmpty())
        assertTrue(income.all { it.type == TransactionType.INCOME && it.isDefault })
        assertTrue(expenses.all { it.type == TransactionType.EXPENSE && it.isDefault })
        assertTrue(income.any { it.name == "Salary" })
        assertTrue(expenses.any { it.name == "Groceries" })

        val before = income.size + expenses.size
        DatabaseSeeder.seed(db.openHelper.writableDatabase)
        val after = db.categoryDao().observeAll().first().size
        assertEquals(before, after)
    }

    @Test
    fun budgetUniqueness_allowsOnlyOneBudgetPerCategoryMonthAndYear() = runTest {
        val category = firstCategory(TransactionType.EXPENSE)
        val budget = BudgetEntity(categoryId = category.id, amount = 10_000L, month = 11, year = 2026)

        val id = db.budgetDao().insert(budget)
        assertTrue(id > 0)

        assertFailsWith<SQLiteConstraintException> {
            db.budgetDao().insert(budget.copy(amount = 20_000L))
        }

        val updatedId = db.budgetDao().save(budget.copy(amount = 25_000L))
        assertEquals(id, updatedId)
        assertEquals(25_000L, db.budgetDao().getById(id)?.amount)
        assertEquals(1, db.budgetDao().observeAll().first().size)
    }

    @Test
    fun databaseRelations_loadTransactionsAndBudgetsForCategory() = runTest {
        val category = firstCategory(TransactionType.EXPENSE)
        val transactionId = db.transactionDao().insert(transaction(category.id))
        val budgetId = db.budgetDao().insert(
            BudgetEntity(categoryId = category.id, amount = 5_000L, month = 11, year = 2026),
        )

        val categoryWithTransactions = db.categoryDao().getCategoryWithTransactions(category.id)
        assertNotNull(categoryWithTransactions)
        assertEquals(category.id, categoryWithTransactions.category.id)
        assertEquals(transactionId, categoryWithTransactions.transactions.single().id)

        val categoryWithBudgets = db.categoryDao().getCategoryWithBudgets(category.id)
        assertNotNull(categoryWithBudgets)
        assertEquals(budgetId, categoryWithBudgets.budgets.single().id)

        val transactionWithCategory = db.transactionDao().getTransactionWithCategory(transactionId)
        assertNotNull(transactionWithCategory)
        assertEquals(category.id, transactionWithCategory.category.id)
    }

    @Test
    fun budgetQueries_filterByMonthAndKeepArchivedCategoryBudgets() = runTest {
        val category = firstCategory(TransactionType.EXPENSE)
        val october = BudgetEntity(
            categoryId = category.id,
            amount = 10_000L,
            month = 10,
            year = 2026,
        )
        val november = october.copy(amount = 20_000L, month = 11)
        db.budgetDao().insert(october)
        db.budgetDao().insert(november)

        val novemberBudgets = db.budgetDao().observeForMonth(11, 2026).first()
        assertEquals(1, novemberBudgets.size)
        assertEquals(20_000L, novemberBudgets.single().amount)
        assertEquals(10_000L, db.budgetDao().getForCategory(category.id, 10, 2026)?.amount)

        db.categoryDao().setArchived(category.id, archived = true)
        val archived = db.categoryDao().getById(category.id)
        assertNotNull(archived)
        assertTrue(archived.isArchived)
        val categoryWithBudgets = db.categoryDao().getCategoryWithBudgets(category.id)
        assertNotNull(categoryWithBudgets)
        assertEquals(2, categoryWithBudgets.budgets.size)
    }

    @Test
    fun archivedCategory_keepsHistoricalTransactions() = runTest {
        val category = firstCategory(TransactionType.EXPENSE)
        val transactionId = db.transactionDao().insert(transaction(category.id))

        db.categoryDao().setArchived(category.id, archived = true)

        val archived = db.categoryDao().getById(category.id)
        assertNotNull(archived)
        assertTrue(archived.isArchived)
        assertNotNull(db.transactionDao().getById(transactionId))
        assertTrue(
            db.categoryDao().observeByType(TransactionType.EXPENSE).first()
                .none { it.id == category.id },
        )
    }

    @Test
    fun entityValidation_rejectsNonPositiveTransactionAmounts() {
        assertFailsWith<IllegalArgumentException> {
            transaction(categoryId = 1L, amount = 0L)
        }
        assertFailsWith<IllegalArgumentException> {
            transaction(categoryId = 1L, amount = -100L)
        }
    }

    private suspend fun firstCategory(type: TransactionType): CategoryEntity =
        db.categoryDao().getByType(type).first()

    private fun transaction(
        categoryId: Long,
        amount: Long = 1_000L,
        type: TransactionType = TransactionType.EXPENSE,
        description: String = "Test transaction",
    ) = TransactionEntity(
        amount = amount,
        type = type,
        categoryId = categoryId,
        description = description,
        date = 1_000L,
        paymentMethod = "CASH",
        createdAt = 100L,
        updatedAt = 100L,
    )
}
