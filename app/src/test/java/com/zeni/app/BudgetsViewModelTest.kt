package com.zeni.app

import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.usecase.CalculateBudgetUsage.BudgetStatus
import com.zeni.app.presentation.screens.budgets.BudgetsViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

class BudgetsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zone = ZoneId.systemDefault()
    private val currentMonth = YearMonth.now()
    private val previousMonth = currentMonth.minusMonths(1)

    private val groceries = Category(
        id = 1L,
        name = "Groceries",
        icon = "cart",
        type = TransactionType.EXPENSE,
    )
    private val fuel = Category(
        id = 2L,
        name = "Fuel",
        icon = "bus",
        type = TransactionType.EXPENSE,
    )
    private val salary = Category(
        id = 3L,
        name = "Salary",
        icon = "wallet",
        type = TransactionType.INCOME,
    )
    private val archived = Category(
        id = 4L,
        name = "Old subscription",
        icon = "repeat",
        type = TransactionType.EXPENSE,
        isArchived = true,
    )

    private fun millis(
        day: Int,
        month: Int = currentMonth.monthValue,
        year: Int = currentMonth.year,
    ): Long = LocalDateTime.of(year, month, day, 12, 0)
        .atZone(zone)
        .toInstant()
        .toEpochMilli()

    private fun transaction(
        id: Long = 0L,
        amount: Long,
        categoryId: Long,
        day: Int = 5,
    ) = Transaction(
        id = id,
        amount = amount,
        type = TransactionType.EXPENSE,
        categoryId = categoryId,
        description = "Budget test $id",
        date = millis(day),
        paymentMethod = "Cash",
        createdAt = millis(day),
    )

    private fun budget(
        id: Long = 1L,
        categoryId: Long = groceries.id,
        amount: Long,
        month: Int = currentMonth.monthValue,
        year: Int = currentMonth.year,
    ) = Budget(id = id, categoryId = categoryId, amount = amount, month = month, year = year)

    private data class Fixture(
        val transactions: FakeTransactionRepository,
        val categories: FakeCategoryRepository,
        val budgets: FakeBudgetRepository,
        val viewModel: BudgetsViewModel,
    )

    private fun fixture(): Fixture {
        val transactions = FakeTransactionRepository()
        val categories = FakeCategoryRepository().apply { seed(groceries, fuel, salary, archived) }
        val budgets = FakeBudgetRepository()
        return Fixture(
            transactions = transactions,
            categories = categories,
            budgets = budgets,
            viewModel = BudgetsViewModel(transactions, categories, budgets),
        )
    }

    @Test
    fun createsBudgetForSelectedMonth() = runTest {
        val (_, _, budgets, viewModel) = fixture()

        viewModel.beginCreateBudget()
        viewModel.saveBudget(groceries.id, "150.50")

        val saved = budgets.saved.single()
        assertEquals(groceries.id, saved.categoryId)
        assertEquals(15_050L, saved.amount)
        assertEquals(currentMonth.monthValue, saved.month)
        assertEquals(currentMonth.year, saved.year)

        val state = viewModel.uiState.first { it.summary.items.size == 1 && !it.isSaving }
        assertEquals(15_050L, state.summary.totalBudgetPaise)
        assertNull(state.editingBudget)
    }

    @Test
    fun editsExistingBudgetWithoutCreatingDuplicate() = runTest {
        val (_, _, budgets, viewModel) = fixture()
        budgets.seed(budget(amount = 10_000L))

        val existing = viewModel.uiState.first { !it.isLoading && it.summary.items.size == 1 }
            .summary.items.single().budget
        viewModel.beginEditBudget(existing)
        viewModel.saveBudget(groceries.id, "250.00")

        assertEquals(existing.id, budgets.updated.single().id)
        assertEquals(25_000L, budgets.updated.single().amount)
        assertTrue(budgets.saved.isEmpty())
        assertEquals(
            25_000L,
            viewModel.uiState.first { it.summary.totalBudgetPaise == 25_000L }
                .summary.totalBudgetPaise,
        )
    }

    @Test
    fun deletesBudget() = runTest {
        val (_, _, budgets, viewModel) = fixture()
        val target = budget(amount = 10_000L)
        budgets.seed(target)
        assertEquals(1, viewModel.uiState.first { !it.isLoading }.summary.items.size)

        viewModel.deleteBudget(target)

        assertEquals(target.id, budgets.deleted.single().id)
        assertTrue(
            viewModel.uiState.first { !it.isLoading && it.summary.items.isEmpty() }
                .summary.items.isEmpty(),
        )
    }

    @Test
    fun rejectsDuplicateBudgetForSameCategoryAndMonth() = runTest {
        val (_, _, budgets, viewModel) = fixture()
        budgets.seed(budget(id = 7L, amount = 10_000L))

        viewModel.beginCreateBudget()
        viewModel.saveBudget(groceries.id, "100.00")

        assertTrue(budgets.saved.isEmpty())
        val state = viewModel.uiState.first { it.error?.contains("already exists") == true }
        assertNotNull(state.error)
        assertNotNull(state.editingBudget)
    }

    @Test
    fun rejectsInvalidAmountAndAllowsZeroBudget() = runTest {
        val (_, _, budgets, viewModel) = fixture()

        viewModel.beginCreateBudget()
        viewModel.saveBudget(groceries.id, "not-a-number")
        assertNotNull(viewModel.uiState.first { it.error != null }.error)
        assertTrue(budgets.saved.isEmpty())

        viewModel.clearError()
        viewModel.saveBudget(groceries.id, "0.00")

        assertEquals(0L, budgets.saved.single().amount)
        val state = viewModel.uiState.first { it.summary.items.size == 1 }
        assertEquals(BudgetStatus.NORMAL, state.summary.items.single().status)
    }

    @Test
    fun monthNavigationRetrievesBudgetsForSelectedMonth() = runTest {
        val (_, _, budgets, viewModel) = fixture()
        budgets.seed(
            budget(id = 1L, amount = 10_000L),
            budget(
                id = 2L,
                categoryId = fuel.id,
                amount = 20_000L,
                month = previousMonth.monthValue,
                year = previousMonth.year,
            ),
        )

        val initial = viewModel.uiState.first { !it.isLoading }
        assertEquals(currentMonth, initial.selectedMonth)
        assertEquals(10_000L, initial.summary.totalBudgetPaise)
        assertFalse(initial.canNavigateNext)

        viewModel.selectPreviousMonth()
        val previous = viewModel.uiState.first {
            it.selectedMonth == previousMonth && it.summary.totalBudgetPaise == 20_000L
        }
        assertTrue(previous.canNavigateNext)
        assertEquals(fuel.id, previous.summary.items.single().budget.categoryId)

        viewModel.selectNextMonth()
        assertEquals(
            currentMonth,
            viewModel.uiState.first { it.selectedMonth == currentMonth }.selectedMonth,
        )
    }

    @Test
    fun usageUpdatesAfterExpenseAddEditDeleteAndCategoryChange() = runTest {
        val (transactions, _, budgets, viewModel) = fixture()
        budgets.seed(
            budget(id = 1L, amount = 10_000L),
            budget(id = 2L, categoryId = fuel.id, amount = 10_000L),
        )

        transactions.addTransaction(transaction(amount = 4_000L, categoryId = groceries.id))
        viewModel.uiState.first {
            it.summary.items.first { item -> item.budget.categoryId == groceries.id }
                .spentPaise == 4_000L
        }

        val added = transactions.added.single()
        transactions.updateTransaction(added.copy(categoryId = fuel.id))
        val afterCategoryChange = viewModel.uiState.first {
            it.summary.items.first { item -> item.budget.categoryId == groceries.id }
                .spentPaise == 0L &&
                it.summary.items.first { item -> item.budget.categoryId == fuel.id }
                    .spentPaise == 4_000L
        }
        assertEquals(4_000L, afterCategoryChange.summary.totalSpentPaise)

        transactions.deleteTransaction(added.copy(categoryId = fuel.id))
        assertEquals(
            0L,
            viewModel.uiState.first { it.summary.totalSpentPaise == 0L }.summary.totalSpentPaise,
        )
    }

    @Test
    fun archivedCategoryWithBudgetIsVisibleButNotOfferedForNewBudgets() = runTest {
        val (_, _, budgets, viewModel) = fixture()
        budgets.seed(budget(id = 9L, categoryId = archived.id, amount = 5_000L))

        val initial = viewModel.uiState.first { !it.isLoading && it.summary.items.size == 1 }
        assertTrue(initial.summary.items.single().isArchived)
        assertEquals("Old subscription", initial.summary.items.single().categoryName)
        assertTrue(initial.categoryOptions.none { it.id == archived.id })

        viewModel.beginEditBudget(initial.summary.items.single().budget)
        val editing = viewModel.uiState.first {
            it.editingBudget?.id == 9L && it.categoryOptions.any { category -> category.id == archived.id }
        }
        assertEquals(9L, editing.editingBudget?.id)
    }

    @Test
    fun repositoryFailureSurfacesErrorAndKeepsEditorOpen() = runTest {
        val (_, _, budgets, viewModel) = fixture()
        budgets.failOnSave = true

        viewModel.beginCreateBudget()
        viewModel.saveBudget(groceries.id, "100.00")

        val state = viewModel.uiState.first { it.error != null && !it.isSaving }
        assertEquals("Database is unavailable", state.error)
        assertNotNull(state.editingBudget)
        assertTrue(budgets.saved.isEmpty())
    }

    @Test
    fun customCategoryCanHaveIndependentMonthlyBudgets() = runTest {
        val (transactions, categories, _, viewModel) = fixture()
        val customId = categories.addCategory(
            Category(name = "Pets", icon = "tag", type = TransactionType.EXPENSE, isDefault = false),
        )
        transactions.seed(
            transaction(id = 1L, amount = 12_000L, categoryId = customId),
            transaction(id = 2L, amount = 5_000L, categoryId = groceries.id), // unbudgeted category should not affect Pets
        )

        viewModel.beginCreateBudget()
        viewModel.saveBudget(customId, "300.00")

        val state = viewModel.uiState.first { !it.isLoading && it.summary.items.size == 1 }
        val item = state.summary.items.single()
        assertEquals("Pets", item.categoryName)
        assertEquals(30_000L, item.budget.amount)
        assertEquals(12_000L, item.spentPaise)
        assertEquals(18_000L, item.remainingPaise)
        assertEquals(12_000L, state.summary.totalSpentPaise)

        // Previous month remains independent with no carried-over budget
        viewModel.selectPreviousMonth()
        val prev = viewModel.uiState.first { !it.isLoading && it.selectedMonth == previousMonth }
        assertTrue(prev.summary.items.isEmpty())
        assertEquals(0L, prev.summary.totalBudgetPaise)
    }
}
