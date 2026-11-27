package com.zeni.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.zeni.app.domain.model.TransactionType

/**
 * A transaction row.
 *
 * [amount] is stored as integer paise (1 INR = 100 paise). Floating point values are
 * never used for money anywhere in Zeni.
 */
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onUpdate = ForeignKey.CASCADE,
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["date"]),
        Index(value = ["type"]),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "amount")
    val amount: Long,
    val type: TransactionType,
    val categoryId: Long,
    val description: String,
    val date: Long,
    val paymentMethod: String,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(amount > 0) { "Transaction amount must be greater than zero (paise)." }
        require(description.isNotBlank()) { "Transaction description must not be blank." }
    }
}
