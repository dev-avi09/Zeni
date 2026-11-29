package com.zeni.app.domain.usecase

import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import java.math.BigInteger
import java.util.Locale

enum class SafeToSpendStatus {
    ON_TRACK,
    WARNING,
    NOT_CONFIGURED,
}

/**
 * A compact snapshot for Home. Reserved money is the unspent portion of essential
 * category budgets; it is never added to expenses or subtracted from the stored balance.
 */
data class SafeToSpend(
    val hasEssentialBudgets: Boolean,
    val availablePaise: Long,
    val reservedPaise: Long,
    /** Display-safe amount, floored at zero. */
    val safeToSpendPaise: Long,
    /** Positive only when reservations exceed the available balance. */
    val shortfallPaise: Long,
    val status: SafeToSpendStatus,
    val categoryNames: List<String> = emptyList(),
) {
    companion object {
        fun notConfigured(availablePaise: Long): SafeToSpend = SafeToSpend(
            hasEssentialBudgets = false,
            availablePaise = availablePaise,
            reservedPaise = 0L,
            safeToSpendPaise = 0L,
            shortfallPaise = 0L,
            status = SafeToSpendStatus.NOT_CONFIGURED,
        )
    }
}

/**
 * Derives "safe to spend" from the balance Home already calculates and the remaining
 * budgets of essential categories. It deliberately does not invent reservations when
 * the user has not configured essential budgets.
 */
object SafeToSpendCalculator {

    /**
     * The app seeds Housing for rent and Utilities for bills; the extra aliases make
     * restored or renamed categories work without a schema change.
     */
    private val EssentialNames = setOf(
        "groceries",
        "travel",
        "housing",
        "rent",
        "utilities",
        "bills",
    )

    fun isEssentialCategory(name: String): Boolean =
        name.trim().lowercase(Locale.ROOT) in EssentialNames

    fun calculate(
        availablePaise: Long,
        budgets: List<Budget>,
        categories: List<Category>,
        transactions: List<Transaction>,
        month: Int,
        year: Int,
    ): SafeToSpend {
        val essentialIds = categories
            .filter { it.type == TransactionType.EXPENSE && isEssentialCategory(it.name) }
            .map { it.id }
            .toSet()
        if (essentialIds.isEmpty()) return SafeToSpend.notConfigured(availablePaise)

        val usage = CalculateBudgetUsage.budgetUsage(
            budgets = budgets,
            categories = categories,
            transactions = transactions,
            month = month,
            year = year,
        )
        val items = usage.items.filter { it.budget.categoryId in essentialIds }
        if (items.isEmpty()) return SafeToSpend.notConfigured(availablePaise)

        var reserved = BigInteger.ZERO
        items.forEach { item ->
            // Overspent budgets reserve nothing; already-spent money is in the balance.
            reserved = reserved.add(BigInteger.valueOf(item.remainingPaise.coerceAtLeast(0L)))
        }

        val difference = BigInteger.valueOf(availablePaise).subtract(reserved)
        val safe = if (difference.signum() > 0) difference else BigInteger.ZERO
        val shortfall = if (difference.signum() < 0) difference.negate() else BigInteger.ZERO

        return SafeToSpend(
            hasEssentialBudgets = true,
            availablePaise = availablePaise,
            reservedPaise = saturate(reserved),
            safeToSpendPaise = saturate(safe),
            shortfallPaise = saturate(shortfall),
            status = if (difference.signum() < 0) SafeToSpendStatus.WARNING else SafeToSpendStatus.ON_TRACK,
            categoryNames = items.map { it.categoryName },
        )
    }

    /** Keeps extreme values from wrapping while staying integer-only. */
    private fun saturate(value: BigInteger): Long = when {
        value > BigInteger.valueOf(Long.MAX_VALUE) -> Long.MAX_VALUE
        value < BigInteger.valueOf(Long.MIN_VALUE) -> Long.MIN_VALUE
        else -> value.toLong()
    }
}
