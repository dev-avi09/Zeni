package com.zeni.app

import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.usecase.CalculateBudgetUsage
import com.zeni.app.domain.usecase.CalculateBudgetUsage.BudgetStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class BudgetCalculationTest {

    private val zone = ZoneId.systemDefault()
    private val groceries = category(1L, "Groceries", "cart")
    private val dining = category(2L, "Food & Dining", "restaurant")

    private fun category(
        id: Long,
        name: String,
        icon: String,
        archived: Boolean = false,
        type: TransactionType = TransactionType.EXPENSE,
    ) = Category(id = id, name = name, icon = icon, type = type, isArchived = archived)

    private fun budget(
        id: Long = 1L,
        categoryId: Long = groceries.id,
        amount: Long,
        month: Int = 11,
        year: Int = 2026,
    ) = Budget(id = id, categoryId = categoryId, amount = amount, month = month, year = year)

    private fun tx(
        id: Long,
        amount: Long,
        dateMillis: Long,
        categoryId: Long = groceries.id,
        type: TransactionType = TransactionType.EXPENSE,
    ) = Transaction(
        id = id,
        amount = amount,
        type = type,
        categoryId = categoryId,
        description = "Budget test $id",
        date = dateMillis,
        paymentMethod = "Cash",
        createdAt = dateMillis,
    )

    private fun millis(day: Int, month: Int = 11, year: Int = 2026): Long =
        LocalDateTime.of(year, month, day, 12, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

    private fun usage(
        budgets: List<Budget> = listOf(budget(amount = 10_000L)),
        categories: List<Category> = listOf(groceries, dining),
        transactions: List<Transaction>,
        month: Int = 11,
        year: Int = 2026,
    ) = CalculateBudgetUsage.budgetUsage(budgets, categories, transactions, month, year)

    @Test
    fun utilizationAndRemainingAreCalculatedInIntegerPaise() {
        val summary = usage(transactions = listOf(tx(1L, 4_000L, millis(5))))

        val item = summary.items.single()
        assertEquals(10_000L, item.budget.amount)
        assertEquals(4_000L, item.spentPaise)
        assertEquals(6_000L, item.remainingPaise)
        assertEquals(4_000, item.utilizationBasisPoints)
        assertEquals(BudgetStatus.NORMAL, item.status)
        assertEquals(10_000L, summary.totalBudgetPaise)
        assertEquals(4_000L, summary.totalSpentPaise)
        assertEquals(6_000L, summary.remainingPaise)
    }

    @Test
    fun noSpendingLeavesFullBudgetRemaining() {
        val item = usage(transactions = emptyList()).items.single()

        assertEquals(0L, item.spentPaise)
        assertEquals(item.budget.amount, item.remainingPaise)
        assertEquals(0, item.utilizationBasisPoints)
        assertEquals(BudgetStatus.NORMAL, item.status)
    }

    @Test
    fun exactlyEightyPercentIsWarning() {
        val item = usage(transactions = listOf(tx(1L, 8_000L, millis(5)))).items.single()

        assertEquals(8_000, item.utilizationBasisPoints)
        assertEquals(2_000L, item.remainingPaise)
        assertEquals(BudgetStatus.WARNING, item.status)
    }

    @Test
    fun exactlyOneHundredPercentIsExceededWithZeroRemaining() {
        val summary = usage(transactions = listOf(tx(1L, 10_000L, millis(5))))
        val item = summary.items.single()

        assertEquals(10_000, item.utilizationBasisPoints)
        assertEquals(0L, item.remainingPaise)
        assertEquals(BudgetStatus.EXCEEDED, item.status)
        assertEquals(BudgetStatus.EXCEEDED, summary.status)
    }

    @Test
    fun spendingOverBudgetProducesNegativeRemainingAndExceededStatus() {
        val summary = usage(
            transactions = listOf(
                tx(1L, 9_000L, millis(3)),
                tx(2L, 6_000L, millis(18)),
            ),
        )
        val item = summary.items.single()

        assertEquals(15_000L, item.spentPaise)
        assertEquals(-5_000L, item.remainingPaise)
        assertEquals(15_000, item.utilizationBasisPoints)
        assertEquals(BudgetStatus.EXCEEDED, item.status)
        assertEquals(-5_000L, summary.remainingPaise)
    }

    @Test
    fun zeroBudgetHandlesNoSpendingAndSpendingSafely() {
        val noSpending = usage(
            budgets = listOf(budget(amount = 0L)),
            transactions = emptyList(),
        ).items.single()
        assertEquals(0, noSpending.utilizationBasisPoints)
        assertEquals(BudgetStatus.NORMAL, noSpending.status)

        val withSpending = usage(
            budgets = listOf(budget(amount = 0L)),
            transactions = listOf(tx(1L, 500L, millis(5))),
        ).items.single()
        assertEquals(Int.MAX_VALUE, withSpending.utilizationBasisPoints)
        assertEquals(-500L, withSpending.remainingPaise)
        assertEquals(BudgetStatus.EXCEEDED, withSpending.status)
    }

    @Test
    fun onlyExpensesInSelectedMonthCountTowardUsage() {
        val summary = usage(
            transactions = listOf(
                tx(1L, 2_000L, millis(1)),
                tx(2L, 3_000L, millis(30)),
                tx(3L, 9_000L, millis(1, month = 10)),
                tx(4L, 9_000L, millis(1, month = 12)),
                tx(5L, 100_000L, millis(10), type = TransactionType.INCOME),
            ),
        )

        assertEquals(5_000L, summary.totalSpentPaise)
        assertEquals(5_000L, summary.items.single().spentPaise)
    }

    @Test
    fun budgetsAreFilteredBySelectedMonthAndYear() {
        val budgets = listOf(
            budget(id = 1L, amount = 10_000L, month = 10, year = 2026),
            budget(id = 2L, amount = 20_000L, month = 11, year = 2026),
            budget(id = 3L, amount = 30_000L, month = 11, year = 2025),
        )
        val transactions = listOf(
            tx(1L, 1_000L, millis(5, month = 10)),
            tx(2L, 7_000L, millis(5, month = 11)),
            tx(3L, 25_000L, millis(5, year = 2025)),
        )

        val november = usage(budgets = budgets, transactions = transactions)
        assertEquals(1, november.items.size)
        assertEquals(20_000L, november.totalBudgetPaise)
        assertEquals(7_000L, november.totalSpentPaise)

        val october = usage(budgets = budgets, transactions = transactions, month = 10)
        assertEquals(10_000L, october.totalBudgetPaise)
        assertEquals(1_000L, october.totalSpentPaise)
    }

    @Test
    fun categoriesWithoutBudgetsDoNotAffectTotals() {
        val summary = usage(
            transactions = listOf(
                tx(1L, 4_000L, millis(5), categoryId = groceries.id),
                tx(2L, 99_000L, millis(6), categoryId = 999L),
                tx(3L, 88_000L, millis(7), categoryId = dining.id),
            ),
        )

        assertEquals(1, summary.items.size)
        assertEquals(groceries.id, summary.items.single().budget.categoryId)
        assertEquals(4_000L, summary.totalSpentPaise)
    }

    @Test
    fun archivedCategoryWithHistoricalBudgetIsShown() {
        val archived = category(7L, "Old subscription", "repeat", archived = true)
        val summary = usage(
            budgets = listOf(budget(id = 7L, categoryId = archived.id, amount = 5_000L)),
            categories = listOf(archived),
            transactions = listOf(tx(1L, 5_000L, millis(9), categoryId = archived.id)),
        )

        val item = summary.items.single()
        assertTrue(item.isArchived)
        assertEquals("Old subscription", item.categoryName)
        assertEquals("repeat", item.categoryIcon)
        assertEquals(5_000L, item.spentPaise)
        assertEquals(BudgetStatus.EXCEEDED, item.status)
        assertFalse(summary.items.any { it.budget.categoryId == groceries.id })
    }

    @Test
    fun multipleBudgetsAggregateIntoTotalsAndItemsAreSortedByName() {
        val summary = usage(
            budgets = listOf(
                budget(id = 1L, categoryId = dining.id, amount = 10_000L),
                budget(id = 2L, categoryId = groceries.id, amount = 10_000L),
            ),
            transactions = listOf(
                tx(1L, 8_500L, millis(5), categoryId = groceries.id),
                tx(2L, 2_000L, millis(6), categoryId = dining.id),
                tx(3L, 2_000L, millis(7), categoryId = dining.id),
            ),
        )

        assertEquals(listOf("Food & Dining", "Groceries"), summary.items.map { it.categoryName })
        assertEquals(20_000L, summary.totalBudgetPaise)
        assertEquals(12_500L, summary.totalSpentPaise)
        assertEquals(7_500L, summary.remainingPaise)
        assertEquals(6_250, summary.utilizationBasisPoints)
        assertEquals(BudgetStatus.NORMAL, summary.status)
    }

    @Test
    fun veryLargeAmountsSaturateWithoutIntegerOverflow() {
        val item = usage(
            budgets = listOf(budget(amount = 1L)),
            transactions = listOf(tx(1L, Long.MAX_VALUE, millis(5))),
        ).items.single()

        assertEquals(Int.MAX_VALUE, item.utilizationBasisPoints)
        assertEquals(1L - Long.MAX_VALUE, item.remainingPaise)
        assertEquals(BudgetStatus.EXCEEDED, item.status)
    }
}
