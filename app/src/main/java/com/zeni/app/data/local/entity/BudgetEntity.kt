package com.zeni.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A monthly budget for one category. The unique index enforces exactly one budget
 * per category per month/year.
 */
@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onUpdate = ForeignKey.CASCADE,
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["categoryId", "month", "year"], unique = true),
    ],
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true)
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
