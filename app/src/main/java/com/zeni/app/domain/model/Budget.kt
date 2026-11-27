package com.zeni.app.domain.model

/**
 * [amount] is an integer number of paise.
 * [month] is 1-based (1 = January).
 */
data class Budget(
    val id: Long = 0,
    val categoryId: Long,
    val amount: Long,
    val month: Int,
    val year: Int,
) {
    init {
        require(amount >= 0) { "Budget amount must not be negative (paise)." }
        require(month in 1..12) { "Budget month must be between 1 and 12." }
        require(year > 0) { "Budget year must be positive." }
    }
}
