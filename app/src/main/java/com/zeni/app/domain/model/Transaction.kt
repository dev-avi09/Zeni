package com.zeni.app.domain.model

/** Direction of money flow. Used by both transactions and categories. */
enum class TransactionType {
    INCOME,
    EXPENSE,
}

/**
 * Domain representation of a transaction.
 *
 * [amount] is always an integer number of paise; it is never a floating point value.
 * [date], [createdAt] and [updatedAt] are Unix timestamps in milliseconds.
 */
data class Transaction(
    val id: Long = 0,
    val amount: Long,
    val type: TransactionType,
    val categoryId: Long,
    val description: String,
    val date: Long,
    val paymentMethod: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
) {
    init {
        require(amount > 0) { "Transaction amount must be greater than zero (paise)." }
        require(description.isNotBlank()) { "Transaction description must not be blank." }
    }
}
