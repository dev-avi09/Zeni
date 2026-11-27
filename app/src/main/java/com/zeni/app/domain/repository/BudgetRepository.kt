package com.zeni.app.domain.repository

import com.zeni.app.domain.model.Budget
import kotlinx.coroutines.flow.Flow

interface BudgetRepository {

    suspend fun saveBudget(budget: Budget): Long

    suspend fun updateBudget(budget: Budget)

    suspend fun deleteBudget(budget: Budget)

    suspend fun getBudget(categoryId: Long, month: Int, year: Int): Budget?

    suspend fun getAllBudgets(): List<Budget>

    fun observeBudgets(): Flow<List<Budget>>

    fun observeBudgetsForMonth(month: Int, year: Int): Flow<List<Budget>>
}
