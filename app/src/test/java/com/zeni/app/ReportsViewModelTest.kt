package com.zeni.app

import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.usecase.FinancialReports
import com.zeni.app.presentation.screens.reports.ReportTab
import com.zeni.app.presentation.screens.reports.ReportsUiState
import com.zeni.app.presentation.screens.reports.ReportsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zone = ZoneId.systemDefault()
    private val currentWeekStart = FinancialReports.startOfWeek(LocalDate.now())
    private val currentMonth = YearMonth.now()
    private val incomeCategory = Category(1L, "Salary", "wallet", TransactionType.INCOME)
    private val pocketMoneyCategory = Category(4L, "Pocket Money", "piggy", TransactionType.INCOME)
    private val expenseCategory = Category(2L, "Groceries", "cart", TransactionType.EXPENSE)

    private fun millis(date: LocalDate): Long =
        date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    private fun tx(
        id: Long,
        amount: Long,
        type: TransactionType,
        date: LocalDate,
        categoryId: Long = expenseCategory.id,
    ): Transaction = Transaction(
        id = id,
        amount = amount,
        type = type,
        categoryId = categoryId,
        description = "Reports ViewModel test $id",
        date = millis(date),
        paymentMethod = "Cash",
        createdAt = millis(date),
    )

    private data class Fixture(
        val transactions: FakeTransactionRepository,
        val categories: FakeCategoryRepository,
        val budgets: FakeBudgetRepository,
        val preferences: FakeUserPreferencesRepository,
        val viewModel: ReportsViewModel,
    )

    private fun fixture(): Fixture {
        val transactions = FakeTransactionRepository()
        val categories = FakeCategoryRepository().apply {
            seed(incomeCategory, pocketMoneyCategory, expenseCategory)
        }
        val budgets = FakeBudgetRepository()
        val preferences = FakeUserPreferencesRepository()
        return Fixture(
            transactions = transactions,
            categories = categories,
            budgets = budgets,
            preferences = preferences,
            viewModel = ReportsViewModel(transactions, categories, budgets, preferences),
        )
    }

    private suspend fun stateOf(viewModel: ReportsViewModel): ReportsUiState =
        viewModel.uiState.first { !it.isLoading }

    @Test
    fun loadsCurrentWeekReportAndObservesOpeningBalanceWithoutUsingIt() = runTest {
        val fixture = fixture()
        fixture.preferences.seed(5_000_000L)
        fixture.transactions.seed(
            tx(1L, 100_000L, TransactionType.INCOME, currentWeekStart, incomeCategory.id),
            tx(2L, 25_000L, TransactionType.EXPENSE, currentWeekStart.plusDays(2L)),
            tx(3L, 900_000L, TransactionType.EXPENSE, currentWeekStart.minusDays(7L)),
        )

        val state = stateOf(fixture.viewModel)

        assertFalse(state.isLoading)
        assertEquals(ReportTab.WEEKLY, state.selectedTab)
        assertEquals(currentWeekStart, state.selectedWeekStart)
        assertFalse(state.canNavigateNextWeek)
        assertNotNull(state.weeklyReport)
        assertEquals(100_000L, state.weeklyReport?.incomePaise)
        assertEquals(25_000L, state.weeklyReport?.expensePaise)
        assertEquals(75_000L, state.weeklyReport?.netSavingsPaise)
        assertEquals(5_000_000L, state.openingBalancePaise)
    }

    @Test
    fun tabSelectionBuildsMonthlyAndHistoricalReports() = runTest {
        val fixture = fixture()
        fixture.transactions.seed(
            tx(1L, 120_000L, TransactionType.INCOME, currentMonth.atDay(5), incomeCategory.id),
            tx(2L, 30_000L, TransactionType.EXPENSE, currentMonth.atDay(6)),
        )

        assertEquals(ReportTab.WEEKLY, stateOf(fixture.viewModel).selectedTab)

        fixture.viewModel.selectTab(ReportTab.MONTHLY)
        val monthlyState = stateOf(fixture.viewModel)
        assertEquals(ReportTab.MONTHLY, monthlyState.selectedTab)
        assertNotNull(monthlyState.monthlyReport)
        assertEquals(120_000L, monthlyState.monthlyReport?.incomePaise)
        assertEquals(30_000L, monthlyState.monthlyReport?.expensePaise)
        assertEquals(7_500, monthlyState.monthlyReport?.savingsRateBasisPoints)

        fixture.viewModel.selectTab(ReportTab.TRENDS)
        val trendsState = stateOf(fixture.viewModel)
        assertEquals(ReportTab.TRENDS, trendsState.selectedTab)
        assertNotNull(trendsState.historicalReport)
        assertEquals(6, trendsState.historicalReport?.months?.size)
    }

    @Test
    fun weekNavigationMovesBySevenDaysAndCannotGoPastCurrentWeek() = runTest {
        val fixture = fixture()

        fixture.viewModel.selectPreviousWeek()
        assertEquals(currentWeekStart.minusWeeks(1L), stateOf(fixture.viewModel).selectedWeekStart)

        fixture.viewModel.selectPreviousWeek()
        assertEquals(currentWeekStart.minusWeeks(2L), stateOf(fixture.viewModel).selectedWeekStart)

        fixture.viewModel.selectNextWeek()
        assertEquals(currentWeekStart.minusWeeks(1L), stateOf(fixture.viewModel).selectedWeekStart)

        fixture.viewModel.selectNextWeek()
        val current = stateOf(fixture.viewModel)
        assertEquals(currentWeekStart, current.selectedWeekStart)
        assertFalse(current.canNavigateNextWeek)

        fixture.viewModel.selectNextWeek()
        assertEquals(currentWeekStart, stateOf(fixture.viewModel).selectedWeekStart)
    }

    @Test
    fun monthNavigationMovesByOneMonthAndCannotGoPastCurrentMonth() = runTest {
        val fixture = fixture()

        fixture.viewModel.selectPreviousMonth()
        assertEquals(currentMonth.minusMonths(1L), stateOf(fixture.viewModel).selectedMonth)
        assertTrue(stateOf(fixture.viewModel).canNavigateNextMonth)

        fixture.viewModel.selectNextMonth()
        val current = stateOf(fixture.viewModel)
        assertEquals(currentMonth, current.selectedMonth)
        assertFalse(current.canNavigateNextMonth)

        fixture.viewModel.selectNextMonth()
        assertEquals(currentMonth, stateOf(fixture.viewModel).selectedMonth)
    }

    @Test
    fun newTransactionUpdatesAllVisibleReportsReactively() = runTest {
        val fixture = fixture()
        val before = stateOf(fixture.viewModel)
        assertEquals(0L, before.weeklyReport?.expensePaise)
        assertEquals(0L, before.monthlyReport?.expensePaise)

        fixture.transactions.addTransaction(
            tx(1L, 7_500L, TransactionType.EXPENSE, currentWeekStart.plusDays(1L)),
        )

        val after = stateOf(fixture.viewModel)
        assertEquals(7_500L, after.weeklyReport?.expensePaise)
        assertEquals(7_500L, after.monthlyReport?.expensePaise)
        assertEquals(7_500L, after.historicalReport?.totalExpensePaise)
    }

    @Test
    fun incomeSourceFilterAppliesToEveryReport() = runTest {
        val fixture = fixture()
        fixture.transactions.seed(
            tx(1L, 500_000L, TransactionType.INCOME, currentWeekStart, incomeCategory.id),
            tx(2L, 200_000L, TransactionType.INCOME, currentWeekStart, pocketMoneyCategory.id),
            tx(3L, 30_000L, TransactionType.EXPENSE, currentWeekStart, expenseCategory.id),
        )

        fixture.viewModel.selectTab(ReportTab.MONTHLY)
        fixture.viewModel.selectIncomeCategory(pocketMoneyCategory.id)
        val state = stateOf(fixture.viewModel)

        assertEquals(pocketMoneyCategory.id, state.selectedIncomeCategoryId)
        assertEquals(listOf(pocketMoneyCategory.id, incomeCategory.id), state.incomeCategories.map { it.id })
        assertEquals(200_000L, state.monthlyReport?.incomePaise)
        assertEquals(0L, state.monthlyReport?.expensePaise)
        assertEquals(0L, state.weeklyReport?.expensePaise)
        assertEquals(0L, state.historicalReport?.totalExpensePaise)

        fixture.viewModel.selectIncomeCategory(null)
        val unfiltered = stateOf(fixture.viewModel)
        assertEquals(700_000L, unfiltered.monthlyReport?.incomePaise)
        assertEquals(30_000L, unfiltered.monthlyReport?.expensePaise)
    }

    @Test
    fun openingBalanceChangesNeverAlterReportTotals() = runTest {
        val fixture = fixture()
        fixture.transactions.seed(
            tx(1L, 50_000L, TransactionType.INCOME, currentMonth.atDay(4), incomeCategory.id),
            tx(2L, 10_000L, TransactionType.EXPENSE, currentMonth.atDay(5)),
        )
        val before = stateOf(fixture.viewModel)

        fixture.preferences.setOpeningBalance(9_999_999L)
        val after = stateOf(fixture.viewModel)

        assertEquals(9_999_999L, after.openingBalancePaise)
        assertEquals(before.weeklyReport?.incomePaise, after.weeklyReport?.incomePaise)
        assertEquals(before.monthlyReport?.incomePaise, after.monthlyReport?.incomePaise)
        assertEquals(before.monthlyReport?.expensePaise, after.monthlyReport?.expensePaise)
        assertEquals(before.historicalReport?.totalIncomePaise, after.historicalReport?.totalIncomePaise)
    }

    @Test
    fun budgetUpdatesAreReflectedInMonthlyComparison() = runTest {
        val fixture = fixture()
        fixture.transactions.seed(
            tx(1L, 12_000L, TransactionType.EXPENSE, currentMonth.atDay(6)),
        )
        fixture.budgets.seed(
            Budget(
                id = 1L,
                categoryId = expenseCategory.id,
                amount = 20_000L,
                month = currentMonth.monthValue,
                year = currentMonth.year,
            ),
        )

        val before = stateOf(fixture.viewModel)
        assertEquals(1, before.monthlyReport?.budgetComparisons?.size)
        assertEquals(20_000L, before.monthlyReport?.budgetComparisons?.first()?.budgetPaise)
        assertEquals(12_000L, before.monthlyReport?.budgetComparisons?.first()?.actualPaise)

        fixture.budgets.updateBudget(
            Budget(
                id = 1L,
                categoryId = expenseCategory.id,
                amount = 10_000L,
                month = currentMonth.monthValue,
                year = currentMonth.year,
            ),
        )

        val after = stateOf(fixture.viewModel)
        assertEquals(10_000L, after.monthlyReport?.budgetComparisons?.first()?.budgetPaise)
        assertEquals(-2_000L, after.monthlyReport?.budgetComparisons?.first()?.remainingPaise)
    }
}
