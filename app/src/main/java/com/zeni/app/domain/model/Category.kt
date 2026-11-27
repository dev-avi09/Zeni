package com.zeni.app.domain.model

data class Category(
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
