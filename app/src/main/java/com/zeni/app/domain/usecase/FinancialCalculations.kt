package com.zeni.app.domain.usecase

import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Pure, reusable financial calculations. All money is Long integer paise; no Float or
 * Double is used for arithmetic. Percentages are expressed as basis points (1% = 100).
 */
object FinancialCalculations {

    data class MonthRange(
        val startMillis: Long,
        /** Exclusive upper bound, so adjacent months never overlap. */
        val endMillisExclusive: Long,
    )

    data class MonthlySummary(
        val incomePaise: Long = 0L,
        val expensePaise: Long = 0L,
    ) {
        val netSavingsPaise: Long
            get() = incomePaise - expensePaise
    }

    data class BalanceSummary(
        val availablePaise: Long,
        val openingBalancePaise: Long?,
        val lifetimeIncomePaise: Long,
        val lifetimeExpensePaise: Long,
    ) {
        /** True when no opening balance was configured, so the balance is transaction-only. */
        val isBasedOnTransactionsOnly: Boolean
            get() = openingBalancePaise == null
    }

    data class MonthlyBalance(
        val yearMonth: YearMonth,
        val initialOpeningBalancePaise: Long?,
        val openingBalancePaise: Long,
        val incomePaise: Long,
        val expensePaise: Long,
        val closingBalancePaise: Long,
        val isFirstTrackedMonth: Boolean,
    )

    data class CategorySpending(
        val categoryId: Long,
        val name: String,
        val icon: String,
        val amountPaise: Long,
        /** Percentage of total monthly expenses, multiplied by 100 (e.g. 25% = 2500). */
        val percentageBasisPoints: Int,
    )

    /** Calendar month boundaries in the device's local time zone. */
    fun monthRange(year: Int, month: Int): MonthRange {
        require(month in 1..12) { "Month must be between 1 and 12." }
        val zone = ZoneId.systemDefault()
        val start = YearMonth.of(year, month).atDay(1).atStartOfDay(zone)
        val end = start.plusMonths(1)
        return MonthRange(
            startMillis = start.toInstant().toEpochMilli(),
            endMillisExclusive = end.toInstant().toEpochMilli(),
        )
    }

    fun monthRange(yearMonth: YearMonth): MonthRange = monthRange(yearMonth.year, yearMonth.monthValue)

    fun isInMonth(dateMillis: Long, range: MonthRange): Boolean =
        dateMillis >= range.startMillis && dateMillis < range.endMillisExclusive

    fun monthlySummary(transactions: List<Transaction>, year: Int, month: Int): MonthlySummary {
        val range = monthRange(year, month)
        var income = 0L
        var expense = 0L
        transactions.forEach { transaction ->
            if (isInMonth(transaction.date, range)) {
                when (transaction.type) {
                    TransactionType.INCOME -> income += transaction.amount
                    TransactionType.EXPENSE -> expense += transaction.amount
                }
            }
        }
        return MonthlySummary(incomePaise = income, expensePaise = expense)
    }

    /**
     * Available balance = opening balance + all-time income - all-time expenses.
     * A null opening balance contributes zero and is reported as transaction-only.
     */
    fun availableBalance(
        transactions: List<Transaction>,
        openingBalancePaise: Long?,
    ): BalanceSummary {
        var income = 0L
        var expense = 0L
        transactions.forEach { transaction ->
            when (transaction.type) {
                TransactionType.INCOME -> income += transaction.amount
                TransactionType.EXPENSE -> expense += transaction.amount
            }
        }
        return BalanceSummary(
            availablePaise = (openingBalancePaise ?: 0L) + income - expense,
            openingBalancePaise = openingBalancePaise,
            lifetimeIncomePaise = income,
            lifetimeExpensePaise = expense,
        )
    }

    /**
     * Computes the opening and closing balance for a specific month.
     *
     * The first tracked month starts from [initialOpeningBalancePaise] (or 0 if unset).
     * Every subsequent month inherits the previous month's closing balance, which equals
     * initialOpeningBalancePaise + net of all transactions strictly before [year]/[month].
     */
    fun monthlyBalance(
        transactions: List<Transaction>,
        initialOpeningBalancePaise: Long?,
        year: Int,
        month: Int,
    ): MonthlyBalance {
        val range = monthRange(year, month)
        var priorNet = 0L
        var income = 0L
        var expense = 0L
        var hasPriorTransactions = false

        transactions.forEach { transaction ->
            val signedAmount = when (transaction.type) {
                TransactionType.INCOME -> transaction.amount
                TransactionType.EXPENSE -> -transaction.amount
            }
            when {
                transaction.date < range.startMillis -> {
                    priorNet += signedAmount
                    hasPriorTransactions = true
                }
                transaction.date < range.endMillisExclusive -> {
                    when (transaction.type) {
                        TransactionType.INCOME -> income += transaction.amount
                        TransactionType.EXPENSE -> expense += transaction.amount
                    }
                }
            }
        }

        val opening = (initialOpeningBalancePaise ?: 0L) + priorNet
        return MonthlyBalance(
            yearMonth = YearMonth.of(year, month),
            initialOpeningBalancePaise = initialOpeningBalancePaise,
            openingBalancePaise = opening,
            incomePaise = income,
            expensePaise = expense,
            closingBalancePaise = opening + income - expense,
            isFirstTrackedMonth = !hasPriorTransactions,
        )
    }

    /**
     * Expense-only grouping for the selected month. Archived categories are kept if they
     * still have transactions, preserving historical reports.
     */
    fun categorySpending(
        transactions: List<Transaction>,
        categories: List<Category>,
        year: Int,
        month: Int,
    ): List<CategorySpending> {
        val range = monthRange(year, month)
        val totalsByCategory = LinkedHashMap<Long, Long>()
        var totalExpense = 0L

        transactions.forEach { transaction ->
            if (transaction.type == TransactionType.EXPENSE && isInMonth(transaction.date, range)) {
                totalsByCategory[transaction.categoryId] =
                    (totalsByCategory[transaction.categoryId] ?: 0L) + transaction.amount
                totalExpense += transaction.amount
            }
        }

        val categoryById = categories.associateBy { it.id }
        return totalsByCategory
            .map { (categoryId, amount) ->
                val category = categoryById[categoryId]
                CategorySpending(
                    categoryId = categoryId,
                    name = category?.name ?: "Uncategorised",
                    icon = category?.icon.orEmpty(),
                    amountPaise = amount,
                    percentageBasisPoints = if (totalExpense == 0L) {
                        0
                    } else {
                        ((amount * 10_000L) / totalExpense).toInt()
                    },
                )
            }
            .sortedWith(compareByDescending<CategorySpending> { it.amountPaise }.thenBy { it.name })
    }

    /** Newest five transactions, regardless of month. */
    fun recentTransactions(transactions: List<Transaction>, limit: Int = 5): List<Transaction> =
        transactions
            .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id })
            .take(limit)

    /** Converts a timestamp to the [YearMonth] containing it (local time zone). */
    fun yearMonthOf(dateMillis: Long): YearMonth =
        Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()).let { YearMonth.from(it) }

    /** Convenience for tests and callers that have a LocalDate. */
    fun millisFor(date: LocalDate): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
