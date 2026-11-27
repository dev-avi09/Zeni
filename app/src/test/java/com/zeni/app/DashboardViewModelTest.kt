package com.zeni.app

import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.ThemeMode
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.presentation.screens.dashboard.DashboardViewModel
import com.zeni.app.presentation.screens.dashboard.firstNameOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val currentMonth: YearMonth = YearMonth.now()
    private val previousMonth: YearMonth = currentMonth.minusMonths(1)
    private val olderMonth: YearMonth = currentMonth.minusMonths(2)

    private val incomeCategory = Category(
        id = 1L,
        name = "Salary",
        icon = "wallet",
        type = TransactionType.INCOME,
    )
    private val expenseCategory = Category(
        id = 2L,
        name = "Groceries",
        icon = "cart",
        type = TransactionType.EXPENSE,
    )
    private val archivedCategory = Category(
        id = 3L,
        name = "Old subscription",
        icon = "repeat",
        type = TransactionType.EXPENSE,
        isArchived = true,
    )

    private fun categories(): FakeCategoryRepository =
        FakeCategoryRepository().apply { seed(incomeCategory, expenseCategory, archivedCategory) }

    private fun date(yearMonth: YearMonth, day: Int = 10, hour: Int = 9): Long =
        LocalDate.of(yearMonth.year, yearMonth.monthValue, day)
            .atTime(hour, 0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    private fun tx(
        id: Long = 0L,
        amount: Long,
        type: TransactionType,
        dateMillis: Long,
        categoryId: Long,
        description: String = "Dashboard transaction",
    ): Transaction = Transaction(
        id = id,
        amount = amount,
        type = type,
        categoryId = categoryId,
        description = description,
        date = dateMillis,
        paymentMethod = "Cash",
        createdAt = dateMillis,
    )

    @Test
    fun dashboardLoadsCurrentMonthMetricsAndTransactionOnlyBalance() = runTest {
        val transactions = FakeTransactionRepository().apply {
            seed(
                tx(1L, 100_000L, TransactionType.INCOME, date(currentMonth, 10), incomeCategory.id, "Salary"),
                tx(2L, 25_000L, TransactionType.EXPENSE, date(currentMonth, 12), expenseCategory.id, "Groceries"),
                tx(3L, 5_000L, TransactionType.EXPENSE, date(currentMonth, 14), archivedCategory.id, "Subscription"),
                tx(4L, 500_000L, TransactionType.INCOME, date(previousMonth), incomeCategory.id, "Previous salary"),
                tx(5L, 50_000L, TransactionType.EXPENSE, date(previousMonth, 12), expenseCategory.id, "Previous shop"),
                tx(6L, 1_000_000L, TransactionType.INCOME, date(olderMonth), incomeCategory.id, "Old income"),
            )
        }
        val viewModel = DashboardViewModel(transactions, categories(), FakeUserPreferencesRepository())

        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(currentMonth, state.selectedMonth)
        assertFalse(state.canNavigateNext)
        assertEquals(100_000L, state.monthlyIncomePaise)
        assertEquals(30_000L, state.monthlyExpensePaise)
        assertEquals(70_000L, state.netSavingsPaise)
        assertEquals(1_520_000L, state.availableBalancePaise)
        assertTrue(state.isBalanceBasedOnTransactionsOnly)
        assertNull(state.openingBalancePaise)
        assertEquals(listOf(2L, 3L), state.categorySpending.map { it.categoryId })
        assertEquals(25_000L, state.categorySpending.first().amountPaise)
        assertEquals("Old subscription", state.categorySpending[1].name)
        assertEquals(listOf(3L, 2L, 1L, 5L, 4L), state.recentTransactions.map { it.id })
    }

    @Test
    fun monthNavigationUpdatesMetricsAndBlocksFutureMonths() = runTest {
        val transactions = FakeTransactionRepository().apply {
            seed(
                tx(1L, 100_000L, TransactionType.INCOME, date(currentMonth), incomeCategory.id),
                tx(2L, 40_000L, TransactionType.EXPENSE, date(previousMonth), expenseCategory.id),
                tx(3L, 200_000L, TransactionType.INCOME, date(olderMonth), incomeCategory.id),
            )
        }
        val viewModel = DashboardViewModel(transactions, categories(), FakeUserPreferencesRepository())

        viewModel.selectPreviousMonth()
        val previousState = viewModel.uiState.first { it.selectedMonth == previousMonth && !it.isLoading }
        assertEquals(0L, previousState.monthlyIncomePaise)
        assertEquals(40_000L, previousState.monthlyExpensePaise)
        assertEquals(-40_000L, previousState.netSavingsPaise)
        assertTrue(previousState.canNavigateNext)

        viewModel.selectNextMonth()
        val currentState = viewModel.uiState.first { it.selectedMonth == currentMonth && !it.isLoading }
        assertEquals(100_000L, currentState.monthlyIncomePaise)
        assertEquals(0L, currentState.monthlyExpensePaise)
        assertFalse(currentState.canNavigateNext)

        viewModel.selectNextMonth()
        val stillCurrent = viewModel.uiState.first { it.selectedMonth == currentMonth && !it.isLoading }
        assertFalse(stillCurrent.canNavigateNext)
    }

    @Test
    fun openingBalanceUpdatesAvailableBalanceWithoutBecomingMonthlyIncome() = runTest {
        val transactions = FakeTransactionRepository().apply {
            seed(
                tx(1L, 100_000L, TransactionType.INCOME, date(currentMonth), incomeCategory.id),
                tx(2L, 25_000L, TransactionType.EXPENSE, date(currentMonth, 12), expenseCategory.id),
            )
        }
        val preferences = FakeUserPreferencesRepository()
        val viewModel = DashboardViewModel(transactions, categories(), preferences)

        val before = viewModel.uiState.first { !it.isLoading }
        assertEquals(75_000L, before.availableBalancePaise)
        assertTrue(before.isBalanceBasedOnTransactionsOnly)

        viewModel.saveOpeningBalance("500.00")
        advanceUntilIdle()
        val afterSave = viewModel.uiState.first { it.openingBalancePaise == 50_000L && !it.isLoading }
        assertEquals(125_000L, afterSave.availableBalancePaise)
        assertEquals(100_000L, afterSave.monthlyIncomePaise)
        assertFalse(afterSave.isBalanceBasedOnTransactionsOnly)

        viewModel.clearOpeningBalance()
        advanceUntilIdle()
        val afterClear = viewModel.uiState.first {
            it.openingBalancePaise == null && !it.isLoading && it.availableBalancePaise == 75_000L
        }
        assertTrue(afterClear.isBalanceBasedOnTransactionsOnly)
        assertEquals(listOf(50_000L, null), preferences.savedValues)
    }

    @Test
    fun invalidOpeningBalanceReportsErrorWithoutChangingBalance() = runTest {
        val transactions = FakeTransactionRepository().apply {
            seed(tx(1L, 100_000L, TransactionType.INCOME, date(currentMonth), incomeCategory.id))
        }
        val viewModel = DashboardViewModel(transactions, categories(), FakeUserPreferencesRepository())

        viewModel.saveOpeningBalance("-10")
        advanceUntilIdle()
        val state = viewModel.uiState.first { it.error != null && !it.isLoading }

        assertTrue(state.error!!.contains("valid opening balance"))
        assertNull(state.openingBalancePaise)
        assertEquals(100_000L, state.availableBalancePaise)
    }

    @Test
    fun zeroOpeningBalanceIsPersistedWithoutChangingMonthlyTotals() = runTest {
        val transactions = FakeTransactionRepository().apply {
            seed(tx(1L, 100_000L, TransactionType.INCOME, date(currentMonth), incomeCategory.id))
        }
        val preferences = FakeUserPreferencesRepository()
        val viewModel = DashboardViewModel(transactions, categories(), preferences)

        assertTrue(viewModel.saveOpeningBalance("0.00"))
        advanceUntilIdle()

        val state = viewModel.uiState.first { it.openingBalancePaise == 0L && !it.isLoading }
        assertEquals(100_000L, state.availableBalancePaise)
        assertEquals(100_000L, state.monthlyIncomePaise)
        assertEquals(0L, state.monthlyExpensePaise)
        assertFalse(state.isBalanceBasedOnTransactionsOnly)
        assertEquals(listOf(0L), preferences.savedValues)
    }

    @Test
    fun dashboardStateUpdatesAfterAddingEditingAndDeletingTransactions() = runTest {
        val transactions = FakeTransactionRepository()
        val viewModel = DashboardViewModel(transactions, categories(), FakeUserPreferencesRepository())

        val savedExpenseId = transactions.addTransaction(
            tx(
                amount = 20_000L,
                type = TransactionType.EXPENSE,
                dateMillis = date(currentMonth, 12),
                categoryId = expenseCategory.id,
                description = "Weekly shop",
            ),
        )
        val afterAdd = viewModel.uiState.first { it.monthlyExpensePaise == 20_000L && !it.isLoading }
        assertEquals(20_000L, afterAdd.categorySpending.single().amountPaise)
        assertEquals(-20_000L, afterAdd.availableBalancePaise)

        val savedExpense = transactions.getTransaction(savedExpenseId)!!
        val editedExpense = savedExpense.copy(amount = 30_000L, description = "Edited shop")
        transactions.updateTransaction(editedExpense)
        val afterEdit = viewModel.uiState.first { it.monthlyExpensePaise == 30_000L && !it.isLoading }
        assertEquals(30_000L, afterEdit.categorySpending.single().amountPaise)
        assertEquals("Edited shop", afterEdit.recentTransactions.single().description)

        val savedIncomeId = transactions.addTransaction(
            tx(
                amount = 100_000L,
                type = TransactionType.INCOME,
                dateMillis = date(currentMonth, 15),
                categoryId = incomeCategory.id,
                description = "Salary",
            ),
        )
        val afterIncome = viewModel.uiState.first { it.monthlyIncomePaise == 100_000L && !it.isLoading }
        assertEquals(70_000L, afterIncome.availableBalancePaise)
        assertEquals(70_000L, afterIncome.netSavingsPaise)

        transactions.deleteTransaction(transactions.getTransaction(savedIncomeId)!!)
        val afterIncomeDelete = viewModel.uiState.first { it.monthlyIncomePaise == 0L && !it.isLoading }
        assertEquals(-30_000L, afterIncomeDelete.availableBalancePaise)

        transactions.deleteTransaction(editedExpense)
        val afterExpenseDelete = viewModel.uiState.first { it.monthlyExpensePaise == 0L && !it.isLoading }
        assertTrue(afterExpenseDelete.categorySpending.isEmpty())
        assertTrue(afterExpenseDelete.recentTransactions.isEmpty())
        assertEquals(0L, afterExpenseDelete.availableBalancePaise)
    }

    @Test
    fun greetingUsesFirstWordOfStoredName() {
        assertEquals("Avi", firstNameOf("Avi Sharma"))
        assertEquals("Avi", firstNameOf("  Avi   Sharma  "))
        assertEquals("AVI", firstNameOf("AVI"))
        assertNull(firstNameOf(null))
        assertNull(firstNameOf("   "))
    }

    @Test
    fun dashboardExposesLocallyStoredDisplayName() = runTest {
        val preferences = FakeUserPreferencesRepository().apply {
            seedProfile(name = "Avi Sharma", mode = ThemeMode.NIGHT)
        }
        val viewModel = DashboardViewModel(
            FakeTransactionRepository(),
            categories(),
            preferences,
        )

        val state = viewModel.uiState.first { !it.isLoading && it.displayName == "Avi Sharma" }
        assertEquals("Avi Sharma", state.displayName)
    }
}
