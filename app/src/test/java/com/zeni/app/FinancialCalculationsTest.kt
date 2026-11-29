package com.zeni.app

import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.usecase.FinancialCalculations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

class FinancialCalculationsTest {

    private val zone = ZoneId.systemDefault()

    private fun millis(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 0,
        minute: Int = 0,
    ): Long = LocalDateTime.of(year, month, day, hour, minute)
        .atZone(zone)
        .toInstant()
        .toEpochMilli()

    private fun tx(
        id: Long,
        amount: Long,
        type: TransactionType,
        date: Long,
        categoryId: Long = 1L,
        description: String = "Transaction $id",
    ): Transaction = Transaction(
        id = id,
        amount = amount,
        type = type,
        categoryId = categoryId,
        description = description,
        date = date,
        paymentMethod = "Cash",
        createdAt = date,
    )

    @Test
    fun monthlyIncomeSumsOnlyIncomeInsideSelectedMonthRegardlessOfTimeOfDay() {
        val transactions = listOf(
            tx(1L, 100_000L, TransactionType.INCOME, millis(2024, 2, 1, 0, 0)),
            tx(2L, 50_000L, TransactionType.INCOME, millis(2024, 2, 29, 23, 59)),
            tx(3L, 20_000L, TransactionType.EXPENSE, millis(2024, 2, 15, 12, 30)),
            tx(4L, 999_999L, TransactionType.INCOME, millis(2024, 1, 31, 23, 59)),
            tx(5L, 999_999L, TransactionType.INCOME, millis(2024, 3, 1, 0, 0)),
        )

        val summary = FinancialCalculations.monthlySummary(transactions, 2024, 2)

        assertEquals(150_000L, summary.incomePaise)
        assertEquals(20_000L, summary.expensePaise)
        assertEquals(130_000L, summary.netSavingsPaise)
    }

    @Test
    fun monthlyExpenseSumsOnlyExpensesInsideSelectedMonth() {
        val transactions = listOf(
            tx(1L, 10_000L, TransactionType.EXPENSE, millis(2024, 12, 1, 9, 0)),
            tx(2L, 25_500L, TransactionType.EXPENSE, millis(2024, 12, 31, 23, 59)),
            tx(3L, 500_000L, TransactionType.INCOME, millis(2024, 12, 15)),
            tx(4L, 700_000L, TransactionType.EXPENSE, millis(2025, 1, 1, 0, 0)),
        )

        val summary = FinancialCalculations.monthlySummary(transactions, 2024, 12)

        assertEquals(500_000L, summary.incomePaise)
        assertEquals(35_500L, summary.expensePaise)
        assertEquals(464_500L, summary.netSavingsPaise)
    }

    @Test
    fun netSavingsCanBeNegative() {
        val transactions = listOf(
            tx(1L, 30_000L, TransactionType.INCOME, millis(2024, 6, 1)),
            tx(2L, 45_000L, TransactionType.EXPENSE, millis(2024, 6, 2)),
        )

        assertEquals(-15_000L, FinancialCalculations.monthlySummary(transactions, 2024, 6).netSavingsPaise)
    }

    @Test
    fun availableBalanceIncludesOpeningBalanceAndLifetimeTransactionsOnly() {
        val transactions = listOf(
            tx(1L, 300_000L, TransactionType.INCOME, millis(2023, 12, 1)),
            tx(2L, 50_000L, TransactionType.EXPENSE, millis(2024, 1, 1)),
            tx(3L, 100_000L, TransactionType.INCOME, millis(2024, 2, 29)),
            tx(4L, 70_000L, TransactionType.EXPENSE, millis(2024, 3, 1)),
        )

        val balance = FinancialCalculations.availableBalance(transactions, 500_000L)

        assertEquals(780_000L, balance.availablePaise)
        assertEquals(500_000L, balance.openingBalancePaise)
        assertEquals(400_000L, balance.lifetimeIncomePaise)
        assertEquals(120_000L, balance.lifetimeExpensePaise)
        assertFalse(balance.isBasedOnTransactionsOnly)
    }

    @Test
    fun availableBalanceWithoutOpeningBalanceIsBasedOnlyOnTransactions() {
        val transactions = listOf(
            tx(1L, 300_000L, TransactionType.INCOME, millis(2023, 12, 1)),
            tx(2L, 50_000L, TransactionType.EXPENSE, millis(2024, 1, 1)),
        )

        val balance = FinancialCalculations.availableBalance(transactions, null)

        assertEquals(250_000L, balance.availablePaise)
        assertEquals(null, balance.openingBalancePaise)
        assertTrue(balance.isBasedOnTransactionsOnly)
    }

    @Test
    fun zeroOpeningBalanceIsConfiguredRatherThanUnset() {
        val balance = FinancialCalculations.availableBalance(emptyList(), 0L)

        assertEquals(0L, balance.availablePaise)
        assertEquals(0L, balance.openingBalancePaise)
        assertFalse(balance.isBasedOnTransactionsOnly)
    }

    @Test
    fun categorySpendingAggregatesExpensesOnlyAndKeepsArchivedCategories() {
        val categories = listOf(
            Category(id = 1L, name = "Groceries", icon = "cart", type = TransactionType.EXPENSE),
            Category(id = 2L, name = "Dining", icon = "restaurant", type = TransactionType.EXPENSE, isArchived = true),
            Category(id = 3L, name = "Salary", icon = "wallet", type = TransactionType.INCOME),
        )
        val transactions = listOf(
            tx(1L, 20_000L, TransactionType.EXPENSE, millis(2024, 2, 3), categoryId = 1L),
            tx(2L, 30_000L, TransactionType.EXPENSE, millis(2024, 2, 20, 18, 0), categoryId = 1L),
            tx(3L, 25_000L, TransactionType.EXPENSE, millis(2024, 2, 29, 23, 0), categoryId = 2L),
            tx(4L, 900_000L, TransactionType.INCOME, millis(2024, 2, 5), categoryId = 3L),
            tx(5L, 400_000L, TransactionType.EXPENSE, millis(2024, 3, 1), categoryId = 1L),
        )

        val spending = FinancialCalculations.categorySpending(transactions, categories, 2024, 2)

        assertEquals(2, spending.size)
        assertEquals(1L, spending[0].categoryId)
        assertEquals("Groceries", spending[0].name)
        assertEquals("cart", spending[0].icon)
        assertEquals(50_000L, spending[0].amountPaise)
        assertEquals(6_666, spending[0].percentageBasisPoints)
        assertEquals(2L, spending[1].categoryId)
        assertEquals("Dining", spending[1].name)
        assertEquals("restaurant", spending[1].icon)
        assertEquals(25_000L, spending[1].amountPaise)
        assertEquals(3_333, spending[1].percentageBasisPoints)
    }

    @Test
    fun monthAndYearBoundariesAreHandledWithExclusiveUpperBound() {
        val range = FinancialCalculations.monthRange(2024, 2)
        val transactions = listOf(
            tx(1L, 100L, TransactionType.INCOME, range.startMillis - 1L),
            tx(2L, 200L, TransactionType.INCOME, range.startMillis),
            tx(3L, 300L, TransactionType.INCOME, range.endMillisExclusive - 1L),
            tx(4L, 400L, TransactionType.INCOME, range.endMillisExclusive),
        )

        val summary = FinancialCalculations.monthlySummary(transactions, 2024, 2)

        assertEquals(500L, summary.incomePaise)
        assertFalse(FinancialCalculations.isInMonth(range.startMillis - 1L, range))
        assertTrue(FinancialCalculations.isInMonth(range.startMillis, range))
        assertTrue(FinancialCalculations.isInMonth(range.endMillisExclusive - 1L, range))
        assertFalse(FinancialCalculations.isInMonth(range.endMillisExclusive, range))

        assertEquals(
            FinancialCalculations.monthRange(2025, 1).startMillis,
            FinancialCalculations.monthRange(2024, 12).endMillisExclusive,
        )
        assertEquals(
            100L,
            FinancialCalculations.monthlySummary(
                listOf(
                    tx(5L, 100L, TransactionType.INCOME, millis(2024, 12, 31, 23, 59)),
                    tx(6L, 200L, TransactionType.INCOME, millis(2025, 1, 1, 0, 0)),
                ),
                2024,
                12,
            ).incomePaise,
        )
    }

    @Test
    fun leapDayIsIncludedOnlyInLeapFebruary() {
        val leapFebruary = FinancialCalculations.monthRange(2024, 2)
        val commonFebruary = FinancialCalculations.monthRange(2023, 2)

        assertTrue(leapFebruary.endMillisExclusive - leapFebruary.startMillis >
            commonFebruary.endMillisExclusive - commonFebruary.startMillis)
        assertTrue(
            FinancialCalculations.isInMonth(millis(2024, 2, 29, 23, 59), leapFebruary),
        )
        assertTrue(
            FinancialCalculations.isInMonth(millis(2023, 2, 28, 23, 59), commonFebruary),
        )
        assertFalse(
            FinancialCalculations.isInMonth(millis(2023, 3, 1, 0, 0), commonFebruary),
        )
        assertEquals(
            YearMonth.of(2024, 2),
            FinancialCalculations.yearMonthOf(millis(2024, 2, 29, 23, 59)),
        )
    }

    @Test
    fun monthlyBalanceCarriesForwardAndIgnoresTransactionsOutsideSelectedMonth() {
        val opening = 50_000L
        val transactions = listOf(
            tx(1L, 100_000L, TransactionType.INCOME, millis(2024, 9, 5)),
            tx(2L, 30_000L, TransactionType.EXPENSE, millis(2024, 9, 15)),
            tx(3L, 20_000L, TransactionType.EXPENSE, millis(2024, 11, 10)),
            tx(4L, 1_000_000L, TransactionType.INCOME, millis(2024, 12, 1)),
        )

        val september = FinancialCalculations.monthlyBalance(transactions, opening, 2024, 9)
        assertEquals(50_000L, september.openingBalancePaise)
        assertEquals(100_000L, september.incomePaise)
        assertEquals(30_000L, september.expensePaise)
        assertEquals(120_000L, september.closingBalancePaise)
        assertTrue(september.isFirstTrackedMonth)

        val october = FinancialCalculations.monthlyBalance(transactions, opening, 2024, 10)
        assertEquals(120_000L, october.openingBalancePaise)
        assertEquals(0L, october.incomePaise)
        assertEquals(0L, october.expensePaise)
        assertEquals(120_000L, october.closingBalancePaise)
        assertFalse(october.isFirstTrackedMonth)

        val november = FinancialCalculations.monthlyBalance(transactions, opening, 2024, 11)
        assertEquals(120_000L, november.openingBalancePaise)
        assertEquals(0L, november.incomePaise) // December income is in the future
        assertEquals(20_000L, november.expensePaise)
        assertEquals(100_000L, november.closingBalancePaise)

        val december = FinancialCalculations.monthlyBalance(transactions, opening, 2024, 12)
        assertEquals(100_000L, december.openingBalancePaise)
        assertEquals(1_000_000L, december.incomePaise)

        val revisedOpening = FinancialCalculations.monthlyBalance(transactions, 80_000L, 2024, 11)
        assertEquals(150_000L, revisedOpening.openingBalancePaise)
        assertEquals(130_000L, revisedOpening.closingBalancePaise)
    }

    @Test
    fun emptyTransactionHistoryProducesZeroesAndEmptyLists() {
        val empty = emptyList<Transaction>()

        val monthly = FinancialCalculations.monthlySummary(empty, 2024, 2)
        assertEquals(0L, monthly.incomePaise)
        assertEquals(0L, monthly.expensePaise)
        assertEquals(0L, monthly.netSavingsPaise)

        val balance = FinancialCalculations.availableBalance(empty, null)
        assertEquals(0L, balance.availablePaise)
        assertEquals(0L, balance.lifetimeIncomePaise)
        assertEquals(0L, balance.lifetimeExpensePaise)
        assertTrue(balance.isBasedOnTransactionsOnly)

        assertTrue(FinancialCalculations.categorySpending(empty, emptyList(), 2024, 2).isEmpty())
        assertTrue(FinancialCalculations.recentTransactions(empty).isEmpty())
    }

    @Test
    fun recentTransactionsReturnsNewestFiveIncludingTiesByDate() {
        val transactions = (1..7).map { day ->
            tx(day.toLong(), 1_000L, TransactionType.INCOME, millis(2024, 5, day, 8 + day))
        }

        val recent = FinancialCalculations.recentTransactions(transactions)

        assertEquals(listOf(7L, 6L, 5L, 4L, 3L), recent.map { it.id })
    }
}
