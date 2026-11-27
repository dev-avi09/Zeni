package com.zeni.app.presentation.screens.addtransaction

import androidx.annotation.StringRes
import com.zeni.app.R
import com.zeni.app.domain.model.Category

/** Presentation metadata for the six built-in income sources. */
internal data class IncomeSourceInfo(
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: String,
    val order: Int,
)

internal object IncomeSources {

    private val byName = mapOf(
        "pocket money" to IncomeSourceInfo(
            R.string.income_source_pocket_money,
            R.string.income_source_pocket_money_description,
            "piggy",
            0,
        ),
        "salary" to IncomeSourceInfo(
            R.string.income_source_salary,
            R.string.income_source_salary_description,
            "wallet",
            1,
        ),
        "gift" to IncomeSourceInfo(
            R.string.income_source_gift,
            R.string.income_source_gift_description,
            "gift",
            2,
        ),
        "gifts" to IncomeSourceInfo(
            R.string.income_source_gift,
            R.string.income_source_gift_description,
            "gift",
            2,
        ),
        "freelance" to IncomeSourceInfo(
            R.string.income_source_freelance,
            R.string.income_source_freelance_description,
            "laptop",
            3,
        ),
        "investment" to IncomeSourceInfo(
            R.string.income_source_investment,
            R.string.income_source_investment_description,
            "chart",
            4,
        ),
        "investments" to IncomeSourceInfo(
            R.string.income_source_investment,
            R.string.income_source_investment_description,
            "chart",
            4,
        ),
        "other" to IncomeSourceInfo(
            R.string.income_source_other,
            R.string.income_source_other_description,
            "plus",
            5,
        ),
        "other income" to IncomeSourceInfo(
            R.string.income_source_other,
            R.string.income_source_other_description,
            "plus",
            5,
        ),
    )

    fun infoFor(category: Category): IncomeSourceInfo? = byName[category.name.trim().lowercase()]

    /**
     * Keeps the six requested sources in the requested order. Custom or legacy income
     * categories stay available below them so no existing classification is lost.
     */
    fun ordered(categories: List<Category>): List<Category> =
        categories.sortedWith(
            compareBy<Category> { infoFor(it)?.order ?: Int.MAX_VALUE }
                .thenBy { infoFor(it)?.order == null }
                .thenBy { it.name.lowercase() },
        )
}
