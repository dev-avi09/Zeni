package com.zeni.app.data.repository

import com.zeni.app.data.local.dao.CategoryDao
import com.zeni.app.data.local.dao.TransactionDao
import com.zeni.app.data.local.entity.CategoryEntity
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CategoryRepositoryImpl(
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
) : CategoryRepository {

    override suspend fun addCategory(category: Category): Long =
        categoryDao.insert(category.toEntity())

    override suspend fun updateCategory(category: Category) =
        categoryDao.update(category.toEntity())

    override suspend fun archiveCategory(id: Long, archived: Boolean) =
        categoryDao.setArchived(id, archived)

    /**
     * Categories that still have transactions must be archived instead of deleted so
     * historical transactions keep their classification.
     */
    override suspend fun deleteCategory(category: Category) {
        if (transactionDao.countForCategory(category.id) > 0) {
            categoryDao.setArchived(category.id, archived = true)
            return
        }
        categoryDao.delete(category.toEntity())
    }

    override suspend fun getCategory(id: Long): Category? =
        categoryDao.getById(id)?.toDomain()

    override suspend fun getAllCategories(): List<Category> =
        categoryDao.getAll().map { it.toDomain() }

    override suspend fun getCategories(type: TransactionType): List<Category> =
        categoryDao.getByType(type).map { it.toDomain() }

    override fun observeCategories(): Flow<List<Category>> =
        categoryDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeCategories(type: TransactionType): Flow<List<Category>> =
        categoryDao.observeByType(type).map { entities -> entities.map { it.toDomain() } }
}

private fun Category.toEntity() = CategoryEntity(
    id = id,
    name = name,
    icon = icon,
    type = type,
    isDefault = isDefault,
    isArchived = isArchived,
)

private fun CategoryEntity.toDomain() = Category(
    id = id,
    name = name,
    icon = icon,
    type = type,
    isDefault = isDefault,
    isArchived = isArchived,
)
