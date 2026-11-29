package com.zeni.app

import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.usecase.SafeToSpendCalculator
import com.zeni.app.domain.usecase.SafeToSpendStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class SafeToSpendCalculatorTest {

    private val currentMonth = YearMonth.now()
    private val previousMonth = currentMonth.minusMonths(1)

    private fun category(id: Long, name: String, type: TransactionType = TransactionType.EXPENSE) =
        Category(id = id, name = name, icon = "cart", type = type)

    private fun date(yearMonth: YearMonth, day: Int = 10): Long =
        LocalDate.of(yearMonth.year, yearMonth.monthValue, day)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    private fun transaction(
        amount: Long,
        type: TransactionType,
        categoryId: Long,
        dateMillis: Long = date(currentMonth),
    ) = Transaction(
        id = 0L,
        amount = amount,
        type = type,
        categoryId = categoryId,
        description = "Safe to spend test",
        date = dateMillis,
        paymentMethod = "Cash",
        createdAt = dateMillis,
    )

    private fun budget(
        id: Long,
        categoryId: Long,
        amount: Long,
        yearMonth: YearMonth = currentMonth,
    ) = Budget(
        id = id,
        categoryId = categoryId,
        amount = amount,
        month = yearMonth.monthValue,
        year = yearMonth.year,
    )

    @Test
    fun reservesOnlyUnspentEssentialBudgets() {
        val income = category(1L, "Salary", TransactionType.INCOME)
        val groceries = category(2L, "Groceries")
        val housing = category(3L, "Housing")
        val travel = category(4L, "Travel")
        val shopping = category(5L, "Shopping")
        val result = SafeToSpendCalculator.calculate(
            availablePaise = 470_000L,
            budgets = listOf(
                budget(1L, groceries.id, 50_000L),
                budget(2L, housing.id, 80_000L),
                budget(3L, travel.id, 30_000L),
                budget(4L, shopping.id, 100_000L),
            ),
            categories = listOf(income, groceries, housing, travel, shopping),
            transactions = listOf(
                transaction(500_000L, TransactionType.INCOME, income.id),
                transaction(20_000L, TransactionType.EXPENSE, groceries.id, date(currentMonth, 12)),
                transaction(10_000L, TransactionType.EXPENSE, housing.id, date(currentMonth, 13)),
            ),
            month = currentMonth.monthValue,
            year = currentMonth.year,
        )

        assertTrue(result.hasEssentialBudgets)
        assertEquals(130_000L, result.reservedPaise)
        assertEquals(340_000L, result.safeToSpendPaise)
        assertEquals(0L, result.shortfallPaise)
        assertEquals(SafeToSpendStatus.ON_TRACK, result.status)
        assertEquals(listOf("Groceries", "Housing", "Travel"), result.categoryNames)
    }

    @Test
    fun recognisesRentAndBillsCategoryAliases() {
        val rent = category(1L, "Rent")
        val bills = category(2L, "Bills")
        val result = SafeToSpendCalculator.calculate(
            availablePaise = 100_000L,
            budgets = listOf(budget(1L, rent.id, 40_000L), budget(2L, bills.id, 20_000L)),
            categories = listOf(rent, bills),
            transactions = emptyList(),
            month = currentMonth.monthValue,
            year = currentMonth.year,
        )

        assertTrue(result.hasEssentialBudgets)
        assertEquals(60_000L, result.reservedPaise)
        assertEquals(40_000L, result.safeToSpendPaise)
        assertEquals(listOf("Bills", "Rent"), result.categoryNames)
    }

    @Test
    fun overspentEssentialBudgetReservesNothing() {
        val groceries = category(1L, "Groceries")
        val result = SafeToSpendCalculator.calculate(
            availablePaise = 100_000L,
            budgets = listOf(budget(1L, groceries.id, 10_000L)),
            categories = listOf(groceries),
            transactions = listOf(
                transaction(15_000L, TransactionType.EXPENSE, groceries.id, date(currentMonth, 12)),
            ),
            month = currentMonth.monthValue,
            year = currentMonth.year,
        )

        assertTrue(result.hasEssentialBudgets)
        assertEquals(0L, result.reservedPaise)
        assertEquals(100_000L, result.safeToSpendPaise)
        assertEquals(SafeToSpendStatus.ON_TRACK, result.status)
    }

    @Test
    fun reportsShortfallWhenReservationsExceedBalance() {
        val groceries = category(1L, "Groceries")
        val result = SafeToSpendCalculator.calculate(
            availablePaise = 30_000L,
            budgets = listOf(budget(1L, groceries.id, 80_000L)),
            categories = listOf(groceries),
            transactions = emptyList(),
            month = currentMonth.monthValue,
            year = currentMonth.year,
        )

        assertEquals(80_000L, result.reservedPaise)
        assertEquals(0L, result.safeToSpendPaise)
        assertEquals(50_000L, result.shortfallPaise)
        assertEquals(SafeToSpendStatus.WARNING, result.status)
    }

    @Test
    fun ignoresBudgetsAndSpendingFromOtherMonths() {
        val groceries = category(1L, "Groceries")
        val budgets = listOf(
            budget(1L, groceries.id, 90_000L, previousMonth),
            budget(2L, groceries.id, 20_000L),
        )
        val transactions = listOf(
            transaction(5_000L, TransactionType.EXPENSE, groceries.id, date(previousMonth, 12)),
        )

        val withoutCurrentBudget = SafeToSpendCalculator.calculate(
            availablePaise = 100_000L,
            budgets = budgets.take(1),
            categories = listOf(groceries),
            transactions = transactions,
            month = currentMonth.monthValue,
            year = currentMonth.year,
        )
        assertFalse(withoutCurrentBudget.hasEssentialBudgets)
        assertEquals(SafeToSpendStatus.NOT_CONFIGURED, withoutCurrentBudget.status)

        val withCurrentBudget = SafeToSpendCalculator.calculate(
            availablePaise = 100_000L,
            budgets = budgets,
            categories = listOf(groceries),
            transactions = transactions,
            month = currentMonth.monthValue,
            year = currentMonth.year,
        )
        assertEquals(20_000L, withCurrentBudget.reservedPaise)
        assertEquals(80_000L, withCurrentBudget.safeToSpendPaise)
    }

    @Test
    fun nonEssentialBudgetsDoNotReserveMoney() {
        val shopping = category(1L, "Shopping")
        val result = SafeToSpendCalculator.calculate(
            availablePaise = 100_000L,
            budgets = listOf(budget(1L, shopping.id, 90_000L)),
            categories = listOf(shopping),
            transactions = emptyList(),
            month = currentMonth.monthValue,
            year = currentMonth.year,
        )

        assertFalse(result.hasEssentialBudgets)
        assertEquals(0L, result.reservedPaise)
        assertEquals(0L, result.safeToSpendPaise)
        assertEquals(SafeToSpendStatus.NOT_CONFIGURED, result.status)
    }

    @Test
    fun extremeValuesAreSaturatedInsteadOfOverflowing() {
        val groceries = category(1L, "Groceries")
        val maxBudget = listOf(budget(1L, groceries.id, Long.MAX_VALUE))

        val noShortfall = SafeToSpendCalculator.calculate(
            availablePaise = Long.MAX_VALUE,
            budgets = maxBudget,
            categories = listOf(groceries),
            transactions = emptyList(),
            month = currentMonth.monthValue,
            year = currentMonth.year,
        )
        assertEquals(Long.MAX_VALUE, noShortfall.reservedPaise)
        assertEquals(0L, noShortfall.safeToSpendPaise)
        assertEquals(0L, noShortfall.shortfallPaise)

        val fullShortfall = SafeToSpendCalculator.calculate(
            availablePaise = 0L,
            budgets = maxBudget,
            categories = listOf(groceries),
            transactions = emptyList(),
            month = currentMonth.monthValue,
            year = currentMonth.year,
        )
        assertEquals(Long.MAX_VALUE, fullShortfall.shortfallPaise)
        assertEquals(SafeToSpendStatus.WARNING, fullShortfall.status)
    }
}
