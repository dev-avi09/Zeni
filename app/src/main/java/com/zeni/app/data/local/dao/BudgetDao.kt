package com.zeni.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.zeni.app.data.local.entity.BudgetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(budget: BudgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(budgets: List<BudgetEntity>)

    @Query("SELECT * FROM budgets ORDER BY id ASC")
    suspend fun getAll(): List<BudgetEntity>

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()

    @Update
    suspend fun update(budget: BudgetEntity)

    @Delete
    suspend fun delete(budget: BudgetEntity)

    @Query("SELECT * FROM budgets WHERE id = :id")
    suspend fun getById(id: Long): BudgetEntity?

    @Query(
        "SELECT * FROM budgets WHERE categoryId = :categoryId " +
            "AND month = :month AND year = :year LIMIT 1",
    )
    suspend fun getForCategory(categoryId: Long, month: Int, year: Int): BudgetEntity?

    @Query("SELECT * FROM budgets ORDER BY year DESC, month DESC, categoryId ASC")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE month = :month AND year = :year ORDER BY categoryId ASC")
    fun observeForMonth(month: Int, year: Int): Flow<List<BudgetEntity>>

    /**
     * Creates the budget or updates the existing one for the same category/month/year.
     * This preserves the one-budget-per-category-per-month invariant without relying on
     * a destructive conflict strategy.
     */
    @Transaction
    suspend fun save(budget: BudgetEntity): Long {
        val existing = getForCategory(budget.categoryId, budget.month, budget.year)
        return if (existing == null) {
            insert(budget)
        } else {
            update(budget.copy(id = existing.id))
            existing.id
        }
    }
}
