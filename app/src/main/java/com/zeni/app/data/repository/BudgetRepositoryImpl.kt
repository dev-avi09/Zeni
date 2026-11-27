package com.zeni.app.data.repository

import com.zeni.app.data.local.dao.BudgetDao
import com.zeni.app.data.local.entity.BudgetEntity
import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.repository.BudgetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BudgetRepositoryImpl(
    private val budgetDao: BudgetDao,
) : BudgetRepository {

    override suspend fun saveBudget(budget: Budget): Long =
        budgetDao.save(budget.toEntity())

    override suspend fun updateBudget(budget: Budget) =
        budgetDao.update(budget.toEntity())

    override suspend fun deleteBudget(budget: Budget) =
        budgetDao.delete(budget.toEntity())

    override suspend fun getBudget(categoryId: Long, month: Int, year: Int): Budget? =
        budgetDao.getForCategory(categoryId, month, year)?.toDomain()

    override suspend fun getAllBudgets(): List<Budget> =
        budgetDao.getAll().map { it.toDomain() }

    override fun observeBudgets(): Flow<List<Budget>> =
        budgetDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeBudgetsForMonth(month: Int, year: Int): Flow<List<Budget>> =
        budgetDao.observeForMonth(month, year).map { entities -> entities.map { it.toDomain() } }
}

private fun Budget.toEntity() = BudgetEntity(
    id = id,
    categoryId = categoryId,
    amount = amount,
    month = month,
    year = year,
)

private fun BudgetEntity.toDomain() = Budget(
    id = id,
    categoryId = categoryId,
    amount = amount,
    month = month,
    year = year,
)
