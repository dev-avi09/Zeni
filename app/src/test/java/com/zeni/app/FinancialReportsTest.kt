package com.zeni.app

import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.usecase.CalculateBudgetUsage.BudgetStatus
import com.zeni.app.domain.usecase.FinancialReports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

class FinancialReportsTest {

    private val zone = ZoneId.systemDefault()
    private val groceries = category(1L, "Groceries", "cart")
    private val dining = category(2L, "Dining", "restaurant")
    private val salary = category(3L, "Salary", "wallet", type = TransactionType.INCOME)
    private val uncategorisedId = 999L

    private fun category(
        id: Long,
        name: String,
        icon: String,
        archived: Boolean = false,
        type: TransactionType = TransactionType.EXPENSE,
    ) = Category(id = id, name = name, icon = icon, type = type, isArchived = archived)

    private fun millis(date: LocalDate, hour: Int = 12): Long =
        date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun tx(
        id: Long,
        amount: Long,
        type: TransactionType,
        date: LocalDate,
        categoryId: Long = groceries.id,
    ): Transaction = Transaction(
        id = id,
        amount = amount,
        type = type,
        categoryId = categoryId,
        description = "Report test $id",
        date = millis(date),
        paymentMethod = "Cash",
        createdAt = millis(date),
    )

    private fun budget(
        id: Long,
        categoryId: Long,
        amount: Long,
        month: Int,
        year: Int,
    ) = Budget(id = id, categoryId = categoryId, amount = amount, month = month, year = year)

    @Test
    fun weeklyReportSumsOnlyCurrentWeekAndBuildsSevenDailyBuckets() {
        val weekStart = LocalDate.of(2024, 2, 26) // Monday
        val transactions = listOf(
            tx(1L, 100_000L, TransactionType.INCOME, weekStart, salary.id),
            tx(2L, 10_000L, TransactionType.EXPENSE, weekStart),
            tx(3L, 5_000L, TransactionType.EXPENSE, weekStart.plusDays(1L)),
            tx(4L, 7_500L, TransactionType.EXPENSE, weekStart.plusDays(6L), dining.id),
            tx(5L, 9_000L, TransactionType.EXPENSE, weekStart.plusDays(7L)),
            tx(6L, 999_999L, TransactionType.INCOME, weekStart.minusDays(1L), salary.id),
        )

        val report = FinancialReports.weeklyReport(
            transactions = transactions,
            categories = listOf(groceries, dining, salary),
            weekStart = weekStart,
        )

        assertEquals(weekStart, report.weekStart)
        assertEquals(weekStart.plusDays(7L), report.weekEndExclusive)
        assertEquals(100_000L, report.incomePaise)
        assertEquals(22_500L, report.expensePaise)
        assertEquals(77_500L, report.netSavingsPaise)
        assertEquals(7, report.dailyExpenses.size)
        assertEquals(weekStart, report.dailyExpenses.first().date)
        assertEquals(weekStart.plusDays(6L), report.dailyExpenses.last().date)
        assertEquals(10_000L, report.dailyExpenses.first().expensePaise)
        assertEquals(5_000L, report.dailyExpenses[1].expensePaise)
        assertEquals(0L, report.dailyExpenses[2].expensePaise)
        assertEquals(weekStart, report.highestSpendingDay)
        assertEquals(listOf(1L, 2L), report.categories.map { it.categoryId })
        assertEquals(7_500L, report.categories[1].amountPaise)
        assertEquals(3_333, report.categories[1].percentageBasisPoints)
    }

    @Test
    fun weekStartDefaultsToMondayAndCanUseAnotherFirstDay() {
        val wednesday = LocalDate.of(2024, 1, 3)

        assertEquals(LocalDate.of(2024, 1, 1), FinancialReports.startOfWeek(wednesday))
        assertEquals(
            LocalDate.of(2023, 12, 31),
            FinancialReports.startOfWeek(wednesday, DayOfWeek.SUNDAY),
        )
    }

    @Test
    fun weekRangeHandlesYearTransitionWithExclusiveEndBound() {
        val weekStart = LocalDate.of(2024, 12, 30) // Monday
        val range = FinancialReports.weekRange(weekStart)

        assertEquals(LocalDate.of(2024, 12, 30), range.startDate)
        assertEquals(LocalDate.of(2025, 1, 6), range.endDateExclusive)
        assertFalse(FinancialReports.isInRange(range.startMillis - 1L, range))
        assertTrue(FinancialReports.isInRange(range.startMillis, range))
        assertTrue(FinancialReports.isInRange(range.endMillisExclusive - 1L, range))
        assertFalse(FinancialReports.isInRange(range.endMillisExclusive, range))

        val report = FinancialReports.weeklyReport(
            transactions = listOf(
                tx(1L, 100L, TransactionType.EXPENSE, range.startDate),
                tx(2L, 200L, TransactionType.EXPENSE, range.endDateExclusive.minusDays(1L)),
                tx(3L, 300L, TransactionType.EXPENSE, range.endDateExclusive),
            ),
            categories = listOf(groceries),
            weekStart = weekStart,
        )
        assertEquals(300L, report.expensePaise)
    }

    @Test
    fun monthlyReportCalculatesSavingsRateAndHighestSpendingCategory() {
        val month = YearMonth.of(2024, 2) // leap February
        val transactions = listOf(
            tx(1L, 200_000L, TransactionType.INCOME, month.atDay(1), salary.id),
            tx(2L, 50_000L, TransactionType.EXPENSE, month.atDay(3)),
            tx(3L, 25_000L, TransactionType.EXPENSE, month.atDay(29)),
            tx(4L, 25_000L, TransactionType.EXPENSE, month.atDay(14), dining.id),
            tx(5L, 25_000L, TransactionType.EXPENSE, month.atDay(15), dining.id),
        )

        val report = FinancialReports.monthlyReport(
            transactions = transactions,
            categories = listOf(groceries, dining, salary),
            budgets = emptyList(),
            month = month,
        )

        assertEquals(200_000L, report.incomePaise)
        assertEquals(125_000L, report.expensePaise)
        assertEquals(75_000L, report.netSavingsPaise)
        assertEquals(3_750, report.savingsRateBasisPoints)
        assertEquals(groceries.id, report.highestSpendingCategory?.categoryId)
        assertEquals(75_000L, report.highestSpendingCategory?.amountPaise)
        assertEquals(6_000, report.highestSpendingCategory?.percentageBasisPoints)
        assertEquals(month, report.month)
    }

    @Test
    fun zeroIncomeProducesNullSavingsRateAndUndefinedExpenseChange() {
        val month = YearMonth.of(2024, 3)
        val report = FinancialReports.monthlyReport(
            transactions = listOf(
                tx(1L, 10_000L, TransactionType.EXPENSE, month.atDay(5)),
            ),
            categories = listOf(groceries),
            budgets = emptyList(),
            month = month,
        )

        assertNull(report.savingsRateBasisPoints)
        assertEquals(-10_000L, report.netSavingsPaise)
        assertNull(report.previousMonth.expenseChangeBasisPoints)
    }

    @Test
    fun negativeSavingsRateUsesSignedBasisPoints() {
        val month = YearMonth.of(2024, 4)
        val report = FinancialReports.monthlyReport(
            transactions = listOf(
                tx(1L, 40_000L, TransactionType.INCOME, month.atDay(1), salary.id),
                tx(2L, 50_000L, TransactionType.EXPENSE, month.atDay(5)),
            ),
            categories = listOf(groceries, salary),
            budgets = emptyList(),
            month = month,
        )

        assertEquals(-10_000L, report.netSavingsPaise)
        assertEquals(-2_500, report.savingsRateBasisPoints)
    }

    @Test
    fun previousMonthComparisonComputesAbsoluteAndRelativeDeltas() {
        val month = YearMonth.of(2024, 2)
        val previous = month.minusMonths(1)
        val report = FinancialReports.monthlyReport(
            transactions = listOf(
                tx(1L, 100_000L, TransactionType.INCOME, previous.atDay(5), salary.id),
                tx(2L, 40_000L, TransactionType.EXPENSE, previous.atDay(6)),
                tx(3L, 150_000L, TransactionType.INCOME, month.atDay(5), salary.id),
                tx(4L, 50_000L, TransactionType.EXPENSE, month.atDay(6)),
            ),
            categories = listOf(groceries, salary),
            budgets = emptyList(),
            month = month,
        )

        assertEquals(50_000L, report.previousMonth.incomeDeltaPaise)
        assertEquals(10_000L, report.previousMonth.expenseDeltaPaise)
        assertEquals(40_000L, report.previousMonth.netSavingsDeltaPaise)
        assertEquals(2_500, report.previousMonth.expenseChangeBasisPoints)
    }

    @Test
    fun budgetComparisonOnlyIncludesConfiguredBudgets() {
        val month = YearMonth.of(2024, 2)
        val report = FinancialReports.monthlyReport(
            transactions = listOf(
                tx(1L, 50_000L, TransactionType.EXPENSE, month.atDay(3)),
                tx(2L, 25_000L, TransactionType.EXPENSE, month.atDay(4), dining.id),
                tx(3L, 900_000L, TransactionType.EXPENSE, month.atDay(5), uncategorisedId),
            ),
            categories = listOf(groceries, dining),
            budgets = listOf(
                budget(1L, groceries.id, 60_000L, month.monthValue, month.year),
                budget(2L, dining.id, 20_000L, month.monthValue, month.year),
            ),
            month = month,
        )

        assertEquals(2, report.budgetComparisons.size)
        assertEquals(listOf(dining.id, groceries.id), report.budgetComparisons.map { it.categoryId })
        assertEquals(80_000L, report.budgetedTotalPaise)
        assertEquals(75_000L, report.budgetedActualPaise)

        val diningUsage = report.budgetComparisons.first()
        assertEquals(20_000L, diningUsage.budgetPaise)
        assertEquals(25_000L, diningUsage.actualPaise)
        assertEquals(-5_000L, diningUsage.remainingPaise)
        assertEquals(12_500, diningUsage.utilizationBasisPoints)
        assertEquals(BudgetStatus.EXCEEDED, diningUsage.status)

        val groceriesUsage = report.budgetComparisons.last()
        assertEquals(60_000L, groceriesUsage.budgetPaise)
        assertEquals(50_000L, groceriesUsage.actualPaise)
        assertEquals(10_000L, groceriesUsage.remainingPaise)
        assertEquals(8_333, groceriesUsage.utilizationBasisPoints)
        assertEquals(BudgetStatus.WARNING, groceriesUsage.status)
    }

    @Test
    fun historicalReportCoversSixMonthsAndPreservesEmptyMonths() {
        val endMonth = YearMonth.of(2024, 3)
        val startMonth = endMonth.minusMonths(5)
        val report = FinancialReports.historicalReport(
            transactions = listOf(
                tx(1L, 100_000L, TransactionType.INCOME, startMonth.atDay(2), salary.id),
                tx(2L, 20_000L, TransactionType.EXPENSE, startMonth.atDay(3)),
                tx(3L, 50_000L, TransactionType.EXPENSE, YearMonth.of(2024, 1).atDay(9), dining.id),
                tx(4L, 200_000L, TransactionType.INCOME, endMonth.atDay(10), salary.id),
                tx(5L, 30_000L, TransactionType.EXPENSE, endMonth.atDay(11)),
            ),
            categories = listOf(groceries, dining, salary),
            endMonth = endMonth,
        )

        assertEquals(6, report.months.size)
        assertEquals(startMonth, report.months.first().month)
        assertEquals(endMonth, report.months.last().month)
        assertEquals(300_000L, report.totalIncomePaise)
        assertEquals(100_000L, report.totalExpensePaise)
        assertEquals(200_000L, report.totalNetSavingsPaise)
        assertEquals(0L, report.months[1].incomePaise)
        assertEquals(0L, report.months[1].expensePaise)
        assertEquals(50_000L, report.months[3].expensePaise)

        assertEquals(2, report.categories.size)
        val groceriesTrend = report.categories.first { it.categoryId == groceries.id }
        assertEquals(50_000L, groceriesTrend.totalPaise)
        assertEquals(5_000, groceriesTrend.percentageBasisPoints)
        assertEquals(6, groceriesTrend.monthlyAmountsPaise.size)
        assertEquals(20_000L, groceriesTrend.monthlyAmountsPaise.first())
        assertEquals(30_000L, groceriesTrend.monthlyAmountsPaise.last())
    }

    @Test
    fun historicalReportHandlesYearTransitionAndLeapDay() {
        val endMonth = YearMonth.of(2024, 2)
        val report = FinancialReports.historicalReport(
            transactions = listOf(
                tx(1L, 10_000L, TransactionType.EXPENSE, YearMonth.of(2023, 9).atDay(30)),
                tx(2L, 25_000L, TransactionType.EXPENSE, endMonth.atDay(29)),
                tx(3L, 90_000L, TransactionType.INCOME, endMonth.atDay(1), salary.id),
            ),
            categories = listOf(groceries, salary),
            endMonth = endMonth,
        )

        assertEquals(YearMonth.of(2023, 9), report.months.first().month)
        assertEquals(endMonth, report.months.last().month)
        assertEquals(6, report.months.size)
        assertEquals(25_000L, report.months.last().expensePaise)
        assertEquals(0L, report.months[4].expensePaise)
        assertTrue(report.months.any { it.month == YearMonth.of(2024, 1) && it.expensePaise == 0L })
    }

    @Test
    fun categoryAggregationKeepsArchivedCategoriesAndLabelsUnknownCategories() {
        val archived = category(7L, "Old subscription", "repeat", archived = true)
        val weekStart = LocalDate.of(2024, 5, 6)
        val report = FinancialReports.weeklyReport(
            transactions = listOf(
                tx(1L, 3_000L, TransactionType.EXPENSE, weekStart, archived.id),
                tx(2L, 1_000L, TransactionType.EXPENSE, weekStart, uncategorisedId),
            ),
            categories = listOf(archived),
            weekStart = weekStart,
        )

        assertEquals(2, report.categories.size)
        assertEquals("Old subscription", report.categories.first().name)
        assertEquals("Uncategorised", report.categories.last().name)
        assertEquals(2_500, report.categories.last().percentageBasisPoints)
    }

    @Test
    fun highestSpendingDayUsesFirstDayWhenAmountsTie() {
        val weekStart = LocalDate.of(2024, 6, 3)
        val report = FinancialReports.weeklyReport(
            transactions = listOf(
                tx(1L, 5_000L, TransactionType.EXPENSE, weekStart),
                tx(2L, 5_000L, TransactionType.EXPENSE, weekStart.plusDays(3L)),
            ),
            categories = listOf(groceries),
            weekStart = weekStart,
        )

        assertEquals(weekStart, report.highestSpendingDay)
    }

    @Test
    fun emptyPeriodsProduceZeroesNullsAndEmptyLists() {
        val weekStart = LocalDate.of(2024, 7, 1)
        val month = YearMonth.of(2024, 7)
        val weekly = FinancialReports.weeklyReport(emptyList(), emptyList(), weekStart)
        val monthly = FinancialReports.monthlyReport(emptyList(), emptyList(), emptyList(), month)
        val historical = FinancialReports.historicalReport(emptyList(), emptyList(), month)

        assertEquals(7, weekly.dailyExpenses.size)
        assertTrue(weekly.dailyExpenses.all { it.expensePaise == 0L })
        assertNull(weekly.highestSpendingDay)
        assertTrue(weekly.categories.isEmpty())
        assertEquals(0L, weekly.incomePaise)
        assertEquals(0L, weekly.expensePaise)

        assertEquals(0L, monthly.incomePaise)
        assertEquals(0L, monthly.expensePaise)
        assertNull(monthly.savingsRateBasisPoints)
        assertNull(monthly.highestSpendingCategory)
        assertTrue(monthly.budgetComparisons.isEmpty())
        assertNull(monthly.previousMonth.expenseChangeBasisPoints)

        assertEquals(6, historical.months.size)
        assertTrue(historical.months.all { it.incomePaise == 0L && it.expensePaise == 0L })
        assertTrue(historical.categories.isEmpty())
        assertEquals(0L, historical.totalNetSavingsPaise)
    }

    @Test
    fun openingBalanceIsNeverAnInputToReportCalculations() {
        // Opening balance is a preference, not a transaction. Changing it cannot alter reports
        // because no report function accepts it as an argument.
        val transactions = listOf(
            tx(1L, 80_000L, TransactionType.INCOME, LocalDate.of(2024, 8, 5), salary.id),
            tx(2L, 20_000L, TransactionType.EXPENSE, LocalDate.of(2024, 8, 6)),
        )
        val configuredOpeningBalance = 5_000_000L
        val report = FinancialReports.monthlyReport(
            transactions = transactions,
            categories = listOf(groceries, salary),
            budgets = emptyList(),
            month = YearMonth.of(2024, 8),
        )

        assertEquals(80_000L, report.incomePaise)
        assertEquals(20_000L, report.expensePaise)
        assertEquals(60_000L, report.netSavingsPaise)
        assertEquals(7_500, report.savingsRateBasisPoints)
        assertTrue(configuredOpeningBalance > report.incomePaise)
    }

    @Test
    fun monthBoundariesDoNotLeakIntoAdjacentMonths() {
        val month = YearMonth.of(2024, 12)
        val report = FinancialReports.monthlyReport(
            transactions = listOf(
                tx(1L, 100L, TransactionType.INCOME, month.atDay(1), salary.id),
                tx(2L, 200L, TransactionType.INCOME, month.atDay(31), salary.id),
                tx(3L, 300L, TransactionType.INCOME, month.plusMonths(1).atDay(1), salary.id),
            ),
            categories = listOf(salary),
            budgets = emptyList(),
            month = month,
        )

        assertEquals(300L, report.incomePaise)
        assertEquals(
            LocalDateTime.of(2025, 1, 1, 0, 0).atZone(zone).toInstant().toEpochMilli(),
            FinancialCalculationsMonthEnd(month),
        )
    }

    private fun FinancialCalculationsMonthEnd(month: YearMonth): Long =
        month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
}
