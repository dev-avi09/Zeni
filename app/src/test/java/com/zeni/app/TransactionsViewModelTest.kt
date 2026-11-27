package com.zeni.app

import com.zeni.app.core.util.Formatters
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.presentation.screens.transactions.TransactionsViewModel
import com.zeni.app.presentation.screens.transactions.filterTransactions
import com.zeni.app.presentation.screens.transactions.groupTransactionsByDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class TransactionsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val salary = Category(id = 1L, name = "Salary", icon = "wallet", type = TransactionType.INCOME)
    private val groceries = Category(id = 2L, name = "Groceries", icon = "cart", type = TransactionType.EXPENSE)
    private val fuel = Category(id = 3L, name = "Fuel", icon = "bus", type = TransactionType.EXPENSE)

    private fun day(offset: Long): Long =
        Formatters.dateToMillis(LocalDate.now().minusDays(offset))

    private fun sampleTransactions() = listOf(
        Transaction(id = 1L, amount = 50_000L, type = TransactionType.INCOME, categoryId = salary.id, description = "Salary", date = day(0) + 1_000L, paymentMethod = "Bank Transfer"),
        Transaction(id = 2L, amount = 1_500L, type = TransactionType.EXPENSE, categoryId = groceries.id, description = "Weekly groceries", date = day(1) + 2_000L, paymentMethod = "UPI"),
        Transaction(id = 3L, amount = 400L, type = TransactionType.EXPENSE, categoryId = fuel.id, description = "Petrol", date = day(3) + 3_000L, paymentMethod = "Card"),
        Transaction(id = 4L, amount = 2_000L, type = TransactionType.INCOME, categoryId = salary.id, description = "Freelance", date = day(5) + 4_000L, paymentMethod = "Cash"),
    )

    private fun fixture(): Triple<FakeTransactionRepository, FakeCategoryRepository, TransactionsViewModel> {
        val transactions = FakeTransactionRepository().apply { seed(*sampleTransactions().toTypedArray()) }
        val categories = FakeCategoryRepository().apply { seed(salary, groceries, fuel) }
        return Triple(transactions, categories, TransactionsViewModel(transactions, categories))
    }

    @Test
    fun observesTransactionsReactivelyFromRepository() = runTest {
        val (transactions, _, viewModel) = fixture()
        assertEquals(4, viewModel.uiState.first { !it.isLoading }.transactions.size)

        transactions.seed(
            Transaction(id = 10L, amount = 100L, type = TransactionType.EXPENSE, categoryId = groceries.id, description = "Snacks", date = day(0), paymentMethod = "Cash"),
        )

        val updated = viewModel.uiState.first { it.transactions.size == 1 }
        assertEquals(10L, updated.transactions.single().id)
        assertEquals(1, updated.groups.size)
    }

    @Test
    fun filtersByTransactionType() = runTest {
        val (_, _, viewModel) = fixture()

        viewModel.onTypeFilterChanged(TransactionType.INCOME)
        val incomes = viewModel.uiState.first { it.filters.type == TransactionType.INCOME }.transactions
        assertEquals(2, incomes.size)
        assertTrue(incomes.all { it.type == TransactionType.INCOME })

        viewModel.onTypeFilterChanged(TransactionType.EXPENSE)
        val expenses = viewModel.uiState.first { it.filters.type == TransactionType.EXPENSE }.transactions
        assertEquals(2, expenses.size)
        assertTrue(expenses.all { it.type == TransactionType.EXPENSE })
    }

    @Test
    fun filtersByCategory() = runTest {
        val (_, _, viewModel) = fixture()

        viewModel.onCategoryFilterChanged(groceries.id)
        val filtered = viewModel.uiState.first { it.filters.categoryId == groceries.id }.transactions
        assertEquals(1, filtered.size)
        assertEquals(groceries.id, filtered.single().categoryId)

        viewModel.onCategoryFilterChanged(null)
        assertEquals(4, viewModel.uiState.first { it.filters.categoryId == null }.transactions.size)
    }

    @Test
    fun filtersBySearchTextInDescriptionAndCategoryName() = runTest {
        val (_, _, viewModel) = fixture()

        viewModel.onQueryChanged("GROCERIES")
        val byCategoryName = viewModel.uiState.first { it.filters.query == "GROCERIES" }.transactions
        assertEquals(1, byCategoryName.size)
        assertEquals("Weekly groceries", byCategoryName.single().description)

        viewModel.onQueryChanged("petrol")
        assertEquals("Petrol", viewModel.uiState.first { it.filters.query == "petrol" }.transactions.single().description)
    }

    @Test
    fun filtersByDateRange() = runTest {
        val (_, _, viewModel) = fixture()

        val start = day(1)
        val end = day(0) + 86_400_000L - 1L
        viewModel.onDateRangeChanged(start, end)

        val filtered = viewModel.uiState.first { it.filters.startDate == start }.transactions
        assertEquals(2, filtered.size)
        assertTrue(filtered.all { it.date in start..end })
    }

    @Test
    fun clearFiltersRestoresFullHistory() = runTest {
        val (_, _, viewModel) = fixture()

        viewModel.onQueryChanged("salary")
        viewModel.onTypeFilterChanged(TransactionType.INCOME)
        viewModel.onCategoryFilterChanged(salary.id)
        viewModel.onDateRangeChanged(day(5), day(0))
        viewModel.clearFilters()

        val state = viewModel.uiState.first { !it.filters.isActive }
        assertEquals(4, state.transactions.size)
        assertEquals(4, state.groups.size)
    }

    @Test
    fun groupsTransactionsByDayNewestFirstWithTotals() {
        val groups = groupTransactionsByDate(sampleTransactions().sortedByDescending { it.date })

        assertEquals(4, groups.size)
        assertTrue(groups.first().dateMillis > groups.last().dateMillis)
        assertEquals(50_000L, groups.first().incomePaise)
        assertEquals(0L, groups.first().expensePaise)
        assertEquals(1_500L, groups[1].expensePaise)
    }

    @Test
    fun pureFilterCombinesAllCriteria() {
        val filtered = filterTransactions(
            transactions = sampleTransactions(),
            categories = listOf(salary, groceries, fuel),
            filters = com.zeni.app.presentation.screens.transactions.TransactionFilters(
                query = "petrol",
                type = TransactionType.EXPENSE,
                categoryId = fuel.id,
                startDate = day(4),
                endDate = day(2) + 86_400_000L - 1L,
            ),
        )
        assertEquals(1, filtered.size)
        assertEquals(3L, filtered.single().id)
    }

    @Test
    fun deletingTransactionCallsRepository() = runTest {
        val (transactions, _, viewModel) = fixture()
        val target = sampleTransactions().first { it.id == 2L }

        viewModel.deleteTransaction(target)

        assertEquals(target.id, transactions.deleted.single().id)
        assertEquals(3, viewModel.uiState.first { !it.isLoading }.transactions.size)
    }

    @Test
    fun archivedCategoriesStayVisibleForHistoryButAreHiddenFromThePicker() = runTest {
        val archived = fuel.copy(id = 4L, name = "Old fuel", isArchived = true)
        val historical = Transaction(
            id = 5L,
            amount = 400L,
            type = TransactionType.EXPENSE,
            categoryId = archived.id,
            description = "Old petrol",
            date = day(1),
            paymentMethod = "Cash",
        )
        val transactions = FakeTransactionRepository().apply {
            seed(*(sampleTransactions() + historical).toTypedArray())
        }
        val categories = FakeCategoryRepository().apply { seed(salary, groceries, archived) }
        val viewModel = TransactionsViewModel(transactions, categories)

        val state = viewModel.uiState.first { !it.isLoading }
        assertFalse(state.categories.any { it.id == archived.id })
        assertTrue(state.allCategories.any { it.id == archived.id })
        assertTrue("Historical transactions must keep their category label", state.groups.any { group ->
            group.transactions.any { it.id == historical.id }
        })

        viewModel.onQueryChanged("old fuel")
        val searched = viewModel.uiState.first { it.filters.query == "old fuel" }
        assertEquals(historical.id, searched.transactions.single().id)

        viewModel.onCategoryFilterChanged(archived.id)
        val filtered = viewModel.uiState.first { it.filters.categoryId == archived.id }
        assertTrue(filtered.categories.any { it.id == archived.id })
        assertEquals(historical.id, filtered.transactions.single().id)
    }
}
