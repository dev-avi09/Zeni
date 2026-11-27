package com.zeni.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.zeni.app.domain.model.TransactionType

/**
 * A transaction category. Archived categories are kept so historical transactions
 * keep their original classification.
 */
@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["name", "type"], unique = true),
        Index(value = ["type"]),
    ],
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val icon: String,
    val type: TransactionType,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false,
) {
    init {
        require(name.isNotBlank()) { "Category name must not be blank." }
    }
}
