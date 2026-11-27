package com.zeni.app.domain.usecase

import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import java.math.BigInteger
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Reporting calculations. All money is Long integer paise and all rates are integer basis
 * points (1% = 100). Opening balance is deliberately not an input: reports only describe
 * transactions that occurred inside the selected reporting period.
 */
object FinancialReports {

    val DEFAULT_FIRST_DAY_OF_WEEK: DayOfWeek = DayOfWeek.MONDAY
    const val DEFAULT_TREND_MONTH_COUNT: Int = 6

    data class ReportRange(
        val startDate: LocalDate,
        /** Exclusive end date, so adjacent periods never overlap. */
        val endDateExclusive: LocalDate,
        val startMillis: Long,
        val endMillisExclusive: Long,
    )

    data class DailyExpense(
        val date: LocalDate,
        val expensePaise: Long,
    )

    data class CategoryAmount(
        val categoryId: Long,
        val name: String,
        val icon: String,
        val amountPaise: Long,
        /** Share of the period's total expenses; 25% = 2500. */
        val percentageBasisPoints: Int,
    )

    data class WeeklyReport(
        val weekStart: LocalDate,
        val weekEndExclusive: LocalDate,
        val incomePaise: Long,
        val expensePaise: Long,
        val netSavingsPaise: Long,
        /** Always contains seven entries, including days with no spending. */
        val dailyExpenses: List<DailyExpense>,
        val highestSpendingDay: LocalDate?,
        val categories: List<CategoryAmount>,
    )

    data class BudgetComparison(
        val categoryId: Long,
        val categoryName: String,
        val categoryIcon: String,
        val budgetPaise: Long,
        val actualPaise: Long,
        /** Negative when spending exceeded the budget. */
        val remainingPaise: Long,
        val utilizationBasisPoints: Int,
        val status: CalculateBudgetUsage.BudgetStatus,
    )

    data class MonthComparison(
        val incomeDeltaPaise: Long,
        val expenseDeltaPaise: Long,
        val netSavingsDeltaPaise: Long,
        /** Null when the previous month's expense was zero, so the change is undefined. */
        val expenseChangeBasisPoints: Int?,
    )

    data class MonthlyReport(
        val month: YearMonth,
        val incomePaise: Long,
        val expensePaise: Long,
        val netSavingsPaise: Long,
        /** Null when income is zero, so savings rate is undefined. */
        val savingsRateBasisPoints: Int?,
        val categories: List<CategoryAmount>,
        val highestSpendingCategory: CategoryAmount?,
        val budgetComparisons: List<BudgetComparison>,
        val budgetedTotalPaise: Long,
        val budgetedActualPaise: Long,
        val previousMonth: MonthComparison,
    )

    data class TrendMonth(
        val month: YearMonth,
        val incomePaise: Long,
        val expensePaise: Long,
        val netSavingsPaise: Long,
    )

    data class CategoryTrend(
        val categoryId: Long,
        val name: String,
        val icon: String,
        val totalPaise: Long,
        val percentageBasisPoints: Int,
        /** Aligned with [HistoricalReport.months]. */
        val monthlyAmountsPaise: List<Long>,
    )

    data class HistoricalReport(
        val months: List<TrendMonth>,
        val categories: List<CategoryTrend>,
        val totalIncomePaise: Long,
        val totalExpensePaise: Long,
        val totalNetSavingsPaise: Long,
    )

    /** Monday-based week start by default; the helper also supports other first days. */
    fun startOfWeek(
        date: LocalDate,
        firstDay: DayOfWeek = DEFAULT_FIRST_DAY_OF_WEEK,
    ): LocalDate = date.with(TemporalAdjusters.previousOrSame(firstDay))

    fun weekRange(
        weekStart: LocalDate,
        firstDay: DayOfWeek = DEFAULT_FIRST_DAY_OF_WEEK,
    ): ReportRange {
        val start = startOfWeek(weekStart, firstDay)
        val end = start.plusDays(7L)
        return ReportRange(
            startDate = start,
            endDateExclusive = end,
            startMillis = FinancialCalculations.millisFor(start),
            endMillisExclusive = FinancialCalculations.millisFor(end),
        )
    }

    fun isInRange(dateMillis: Long, range: ReportRange): Boolean =
        dateMillis >= range.startMillis && dateMillis < range.endMillisExclusive

    fun weeklyReport(
        transactions: List<Transaction>,
        categories: List<Category>,
        weekStart: LocalDate,
        firstDay: DayOfWeek = DEFAULT_FIRST_DAY_OF_WEEK,
    ): WeeklyReport {
        val range = weekRange(weekStart, firstDay)
        var income = 0L
        var expense = 0L
        transactions.forEach { transaction ->
            if (isInRange(transaction.date, range)) {
                when (transaction.type) {
                    TransactionType.INCOME -> income += transaction.amount
                    TransactionType.EXPENSE -> expense += transaction.amount
                }
            }
        }

        val spentByDay = LinkedHashMap<LocalDate, Long>()
        transactions.forEach { transaction ->
            if (transaction.type == TransactionType.EXPENSE && isInRange(transaction.date, range)) {
                val day = Instant.ofEpochMilli(transaction.date)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                spentByDay[day] = (spentByDay[day] ?: 0L) + transaction.amount
            }
        }
        val dailyExpenses = (0L..6L).map { offset ->
            val day = range.startDate.plusDays(offset)
            DailyExpense(date = day, expensePaise = spentByDay[day] ?: 0L)
        }
        val highestSpendingDay = dailyExpenses
            .filter { it.expensePaise > 0L }
            .maxByOrNull { it.expensePaise }
            ?.date

        return WeeklyReport(
            weekStart = range.startDate,
            weekEndExclusive = range.endDateExclusive,
            incomePaise = income,
            expensePaise = expense,
            netSavingsPaise = income - expense,
            dailyExpenses = dailyExpenses,
            highestSpendingDay = highestSpendingDay,
            categories = categoryAmounts(transactions, categories, range),
        )
    }

    fun monthlyReport(
        transactions: List<Transaction>,
        categories: List<Category>,
        budgets: List<Budget>,
        month: YearMonth,
    ): MonthlyReport {
        val summary = FinancialCalculations.monthlySummary(
            transactions = transactions,
            year = month.year,
            month = month.monthValue,
        )
        val amounts = FinancialCalculations.categorySpending(
            transactions = transactions,
            categories = categories,
            year = month.year,
            month = month.monthValue,
        ).map { spending ->
            CategoryAmount(
                categoryId = spending.categoryId,
                name = spending.name,
                icon = spending.icon,
                amountPaise = spending.amountPaise,
                percentageBasisPoints = spending.percentageBasisPoints,
            )
        }

        val previous = month.minusMonths(1L)
        val previousSummary = FinancialCalculations.monthlySummary(
            transactions = transactions,
            year = previous.year,
            month = previous.monthValue,
        )
        val comparison = MonthComparison(
            incomeDeltaPaise = summary.incomePaise - previousSummary.incomePaise,
            expenseDeltaPaise = summary.expensePaise - previousSummary.expensePaise,
            netSavingsDeltaPaise = summary.netSavingsPaise - previousSummary.netSavingsPaise,
            expenseChangeBasisPoints = if (previousSummary.expensePaise == 0L) {
                null
            } else {
                basisPoints(
                    summary.expensePaise - previousSummary.expensePaise,
                    previousSummary.expensePaise,
                )
            },
        )

        val budgetUsage = CalculateBudgetUsage.budgetUsage(
            budgets = budgets,
            categories = categories,
            transactions = transactions,
            month = month.monthValue,
            year = month.year,
        )
        val comparisons = budgetUsage.items.map { item ->
            BudgetComparison(
                categoryId = item.budget.categoryId,
                categoryName = item.categoryName,
                categoryIcon = item.categoryIcon,
                budgetPaise = item.budget.amount,
                actualPaise = item.spentPaise,
                remainingPaise = item.remainingPaise,
                utilizationBasisPoints = item.utilizationBasisPoints,
                status = item.status,
            )
        }

        return MonthlyReport(
            month = month,
            incomePaise = summary.incomePaise,
            expensePaise = summary.expensePaise,
            netSavingsPaise = summary.netSavingsPaise,
            savingsRateBasisPoints = if (summary.incomePaise == 0L) {
                null
            } else {
                basisPoints(summary.netSavingsPaise, summary.incomePaise)
            },
            categories = amounts,
            highestSpendingCategory = amounts.firstOrNull(),
            budgetComparisons = comparisons,
            budgetedTotalPaise = budgetUsage.totalBudgetPaise,
            budgetedActualPaise = budgetUsage.totalSpentPaise,
            previousMonth = comparison,
        )
    }

    fun historicalReport(
        transactions: List<Transaction>,
        categories: List<Category>,
        endMonth: YearMonth,
        monthCount: Int = DEFAULT_TREND_MONTH_COUNT,
    ): HistoricalReport {
        require(monthCount > 0) { "Month count must be positive." }
        val months = (monthCount - 1 downTo 0).map { offset -> endMonth.minusMonths(offset.toLong()) }
        val ranges = months.map { FinancialCalculations.monthRange(it) }

        val trends = months.mapIndexed { index, month ->
            var income = 0L
            var expense = 0L
            transactions.forEach { transaction ->
                if (FinancialCalculations.isInMonth(transaction.date, ranges[index])) {
                    when (transaction.type) {
                        TransactionType.INCOME -> income += transaction.amount
                        TransactionType.EXPENSE -> expense += transaction.amount
                    }
                }
            }
            TrendMonth(
                month = month,
                incomePaise = income,
                expensePaise = expense,
                netSavingsPaise = income - expense,
            )
        }

        val totalsByCategory = LinkedHashMap<Long, MutableList<Long>>()
        var totalExpense = 0L
        transactions.forEachIndexed outer@{ _, transaction ->
            if (transaction.type != TransactionType.EXPENSE) return@outer
            val index = ranges.indexOfFirst { FinancialCalculations.isInMonth(transaction.date, it) }
            if (index < 0) return@outer
            val monthly = totalsByCategory.getOrPut(transaction.categoryId) {
                MutableList(monthCount) { 0L }
            }
            monthly[index] += transaction.amount
            totalExpense += transaction.amount
        }

        val categoryById = categories.associateBy { it.id }
        val categoryTrends = totalsByCategory.map { (categoryId, monthly) ->
            val total = monthly.fold(0L) { sum, amount -> sum + amount }
            val category = categoryById[categoryId]
            CategoryTrend(
                categoryId = categoryId,
                name = category?.name ?: "Uncategorised",
                icon = category?.icon.orEmpty(),
                totalPaise = total,
                percentageBasisPoints = basisPoints(total, totalExpense),
                monthlyAmountsPaise = monthly,
            )
        }.sortedWith(compareByDescending<CategoryTrend> { it.totalPaise }.thenBy { it.name })

        return HistoricalReport(
            months = trends,
            categories = categoryTrends,
            totalIncomePaise = trends.fold(0L) { sum, trend -> sum + trend.incomePaise },
            totalExpensePaise = trends.fold(0L) { sum, trend -> sum + trend.expensePaise },
            totalNetSavingsPaise = trends.fold(0L) { sum, trend -> sum + trend.netSavingsPaise },
        )
    }

    private fun categoryAmounts(
        transactions: List<Transaction>,
        categories: List<Category>,
        range: ReportRange,
    ): List<CategoryAmount> {
        val totals = LinkedHashMap<Long, Long>()
        var total = 0L
        transactions.forEach { transaction ->
            if (transaction.type == TransactionType.EXPENSE && isInRange(transaction.date, range)) {
                totals[transaction.categoryId] = (totals[transaction.categoryId] ?: 0L) + transaction.amount
                total += transaction.amount
            }
        }
        val categoryById = categories.associateBy { it.id }
        return totals.map { (categoryId, amount) ->
            val category = categoryById[categoryId]
            CategoryAmount(
                categoryId = categoryId,
                name = category?.name ?: "Uncategorised",
                icon = category?.icon.orEmpty(),
                amountPaise = amount,
                percentageBasisPoints = basisPoints(amount, total),
            )
        }.sortedWith(compareByDescending<CategoryAmount> { it.amountPaise }.thenBy { it.name })
    }

    /** Integer-only percentage with saturation at Int bounds. */
    private fun basisPoints(numerator: Long, denominator: Long): Int {
        if (denominator == 0L) return 0
        val value = BigInteger.valueOf(numerator)
            .multiply(BigInteger.valueOf(10_000L))
            .divide(BigInteger.valueOf(denominator))
        return when {
            value.bitLength() > 31 && value.signum() > 0 -> Int.MAX_VALUE
            value.bitLength() > 31 -> Int.MIN_VALUE
            else -> value.toInt()
        }
    }
}
