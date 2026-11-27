package com.zeni.app.domain.repository

import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {

    suspend fun addCategory(category: Category): Long

    suspend fun updateCategory(category: Category)

    suspend fun archiveCategory(id: Long, archived: Boolean)

    suspend fun deleteCategory(category: Category)

    suspend fun getCategory(id: Long): Category?

    suspend fun getAllCategories(): List<Category>

    suspend fun getCategories(type: TransactionType): List<Category>

    fun observeCategories(): Flow<List<Category>>

    fun observeCategories(type: TransactionType): Flow<List<Category>>
}
