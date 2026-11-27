package com.zeni.app.domain.usecase

import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import java.math.BigInteger

/**
 * Domain-level budget calculations. All money is Long integer paise; all percentages are
 * integer basis points (1% = 100). No Float or Double is used for monetary arithmetic.
 */
object CalculateBudgetUsage {

    const val WARNING_THRESHOLD_BASIS_POINTS: Int = 8_000
    const val EXCEEDED_THRESHOLD_BASIS_POINTS: Int = 10_000

    enum class BudgetStatus {
        NORMAL,
        WARNING,
        EXCEEDED,
    }

    data class CategoryBudgetUsage(
        val budget: Budget,
        val categoryName: String,
        val categoryIcon: String,
        val isArchived: Boolean,
        val spentPaise: Long,
        /** May be negative when spending exceeds the budget. */
        val remainingPaise: Long,
        /** Basis points; Int.MAX_VALUE means undefined (a zero budget with spending). */
        val utilizationBasisPoints: Int,
        val status: BudgetStatus,
    )

    data class BudgetSummary(
        val month: Int,
        val year: Int,
        val totalBudgetPaise: Long = 0L,
        /** Only spending in categories that have a budget for this month. */
        val totalSpentPaise: Long = 0L,
        val remainingPaise: Long = 0L,
        val utilizationBasisPoints: Int = 0,
        val status: BudgetStatus = BudgetStatus.NORMAL,
        val items: List<CategoryBudgetUsage> = emptyList(),
    )

    /**
     * Builds usage for the selected month. Categories without a budget are ignored in the
     * totals; archived categories are still shown when they have a historical budget.
     */
    fun budgetUsage(
        budgets: List<Budget>,
        categories: List<Category>,
        transactions: List<Transaction>,
        month: Int,
        year: Int,
    ): BudgetSummary {
        val range = FinancialCalculations.monthRange(year, month)
        val categoryById = categories.associateBy { it.id }
        val spentByCategory = LinkedHashMap<Long, Long>()

        transactions.forEach { transaction ->
            if (transaction.type == TransactionType.EXPENSE &&
                FinancialCalculations.isInMonth(transaction.date, range)
            ) {
                spentByCategory[transaction.categoryId] =
                    (spentByCategory[transaction.categoryId] ?: 0L) + transaction.amount
            }
        }

        val items = budgets
            .filter { it.month == month && it.year == year }
            .map { budget ->
                val spent = spentByCategory[budget.categoryId] ?: 0L
                val utilization = utilizationBasisPoints(spent, budget.amount)
                val category = categoryById[budget.categoryId]
                CategoryBudgetUsage(
                    budget = budget,
                    categoryName = category?.name ?: "Uncategorised",
                    categoryIcon = category?.icon.orEmpty(),
                    isArchived = category?.isArchived == true,
                    spentPaise = spent,
                    remainingPaise = budget.amount - spent,
                    utilizationBasisPoints = utilization,
                    status = statusFor(spent, budget.amount, utilization),
                )
            }
            .sortedWith(compareBy<CategoryBudgetUsage> { it.categoryName }.thenBy { it.budget.categoryId })

        val totalBudget = items.fold(0L) { total, item -> total + item.budget.amount }
        val totalSpent = items.fold(0L) { total, item -> total + item.spentPaise }
        val totalUtilization = utilizationBasisPoints(totalSpent, totalBudget)

        return BudgetSummary(
            month = month,
            year = year,
            totalBudgetPaise = totalBudget,
            totalSpentPaise = totalSpent,
            remainingPaise = totalBudget - totalSpent,
            utilizationBasisPoints = totalUtilization,
            status = statusFor(totalSpent, totalBudget, totalUtilization),
            items = items,
        )
    }

    /** Integer-only division with saturation, so huge values cannot overflow an Int. */
    private fun utilizationBasisPoints(spentPaise: Long, budgetPaise: Long): Int {
        if (budgetPaise <= 0L) return if (spentPaise > 0L) Int.MAX_VALUE else 0
        val value = BigInteger.valueOf(spentPaise)
            .multiply(BigInteger.valueOf(10_000L))
            .divide(BigInteger.valueOf(budgetPaise))
        return if (value.bitLength() > 31) Int.MAX_VALUE else value.toInt()
    }

    private fun statusFor(
        spentPaise: Long,
        budgetPaise: Long,
        utilizationBasisPoints: Int,
    ): BudgetStatus = when {
        budgetPaise <= 0L -> if (spentPaise > 0L) BudgetStatus.EXCEEDED else BudgetStatus.NORMAL
        utilizationBasisPoints >= EXCEEDED_THRESHOLD_BASIS_POINTS -> BudgetStatus.EXCEEDED
        utilizationBasisPoints >= WARNING_THRESHOLD_BASIS_POINTS -> BudgetStatus.WARNING
        else -> BudgetStatus.NORMAL
    }
}
