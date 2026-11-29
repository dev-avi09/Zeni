package com.zeni.app

import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.ThemeMode
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.repository.BudgetRepository
import com.zeni.app.domain.repository.CategoryRepository
import com.zeni.app.domain.repository.TransactionRepository
import com.zeni.app.domain.repository.LastExportInfo
import com.zeni.app.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class FakeTransactionRepository : TransactionRepository {

    private var nextId = 1L
    private val _transactions = MutableStateFlow<List<Transaction>>(emptyList())

    val added = mutableListOf<Transaction>()
    val updated = mutableListOf<Transaction>()
    val deleted = mutableListOf<Transaction>()

    var failOnAdd = false
    var failOnUpdate = false
    var failOnDelete = false
    var beforeAdd: (suspend () -> Unit)? = null

    fun seed(vararg transactions: Transaction) {
        _transactions.value = transactions.toList()
        nextId = (transactions.maxOfOrNull { it.id } ?: 0L) + 1L
    }

    override suspend fun addTransaction(transaction: Transaction): Long {
        beforeAdd?.invoke()
        if (failOnAdd) throw RuntimeException("Database is unavailable")
        val withId = if (transaction.id == 0L) transaction.copy(id = nextId++) else transaction
        added += withId
        _transactions.value = _transactions.value + withId
        return withId.id
    }

    override suspend fun updateTransaction(transaction: Transaction) {
        if (failOnUpdate) throw RuntimeException("Database is unavailable")
        updated += transaction
        _transactions.value = _transactions.value.map { if (it.id == transaction.id) transaction else it }
    }

    override suspend fun deleteTransaction(transaction: Transaction) {
        if (failOnDelete) throw RuntimeException("Database is unavailable")
        deleted += transaction
        _transactions.value = _transactions.value.filterNot { it.id == transaction.id }
    }

    override suspend fun getTransaction(id: Long): Transaction? =
        _transactions.value.firstOrNull { it.id == id }

    override suspend fun getAllTransactions(): List<Transaction> = _transactions.value

    override suspend fun getTransactionsByType(type: TransactionType): List<Transaction> =
        _transactions.value.filter { it.type == type }

    override fun observeTransactions(): Flow<List<Transaction>> = _transactions

    override fun observeTransactionsByType(type: TransactionType): Flow<List<Transaction>> =
        _transactions.map { items -> items.filter { it.type == type } }

    override fun observeTransactionsByCategory(categoryId: Long): Flow<List<Transaction>> =
        _transactions.map { items -> items.filter { it.categoryId == categoryId } }

    override fun observeTransactionsBetween(startDate: Long, endDate: Long): Flow<List<Transaction>> =
        _transactions.map { items -> items.filter { it.date in startDate..endDate } }
}

class FakeCategoryRepository : CategoryRepository {

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    var failOnObserve = false

    fun seed(vararg categories: Category) {
        _categories.value = categories.toList()
    }

    override suspend fun addCategory(category: Category): Long {
        val nextId = if (category.id > 0L) {
            category.id
        } else {
            (_categories.value.maxOfOrNull { it.id } ?: 0L) + 1L
        }
        val stored = category.copy(id = nextId)
        _categories.value = _categories.value + stored
        return nextId
    }

    override suspend fun updateCategory(category: Category) = Unit

    override suspend fun archiveCategory(id: Long, archived: Boolean) {
        _categories.value = _categories.value.map {
            if (it.id == id) it.copy(isArchived = archived) else it
        }
    }

    override suspend fun deleteCategory(category: Category) {
        _categories.value = _categories.value.filterNot { it.id == category.id }
    }

    override suspend fun getCategory(id: Long): Category? =
        _categories.value.firstOrNull { it.id == id }

    override suspend fun getAllCategories(): List<Category> = _categories.value

    override suspend fun getCategories(type: TransactionType): List<Category> =
        _categories.value.filter { it.type == type }

    override fun observeCategories(): Flow<List<Category>> =
        if (failOnObserve) {
            flow { throw RuntimeException("Categories are unavailable") }
        } else {
            _categories
        }

    override fun observeCategories(type: TransactionType): Flow<List<Category>> =
        _categories.map { items -> items.filter { it.type == type } }
}

class FakeBudgetRepository : BudgetRepository {

    private var nextId = 1L
    private val _budgets = MutableStateFlow<List<Budget>>(emptyList())

    val saved = mutableListOf<Budget>()
    val updated = mutableListOf<Budget>()
    val deleted = mutableListOf<Budget>()

    var failOnSave = false
    var failOnUpdate = false
    var failOnDelete = false

    fun seed(vararg budgets: Budget) {
        _budgets.value = budgets.toList()
        nextId = (budgets.maxOfOrNull { it.id } ?: 0L) + 1L
    }

    override suspend fun saveBudget(budget: Budget): Long {
        if (failOnSave) throw RuntimeException("Database is unavailable")
        val existing = find(budget.categoryId, budget.month, budget.year)
        val toSave = when {
            budget.id != 0L -> budget
            existing != null -> budget.copy(id = existing.id)
            else -> budget.copy(id = nextId++)
        }
        rejectDuplicate(toSave)
        _budgets.value = if (existing == null) {
            _budgets.value + toSave
        } else {
            _budgets.value.map { if (it.id == existing.id) toSave else it }
        }
        saved += toSave
        return toSave.id
    }

    override suspend fun updateBudget(budget: Budget) {
        if (failOnUpdate) throw RuntimeException("Database is unavailable")
        rejectDuplicate(budget)
        _budgets.value = _budgets.value.map { if (it.id == budget.id) budget else it }
        updated += budget
    }

    override suspend fun deleteBudget(budget: Budget) {
        if (failOnDelete) throw RuntimeException("Database is unavailable")
        _budgets.value = _budgets.value.filterNot { it.id == budget.id }
        deleted += budget
    }

    override suspend fun getBudget(categoryId: Long, month: Int, year: Int): Budget? =
        find(categoryId, month, year)

    override suspend fun getAllBudgets(): List<Budget> = _budgets.value

    override fun observeBudgets(): Flow<List<Budget>> = _budgets

    override fun observeBudgetsForMonth(month: Int, year: Int): Flow<List<Budget>> =
        _budgets.map { budgets -> budgets.filter { it.month == month && it.year == year } }

    private fun find(categoryId: Long, month: Int, year: Int): Budget? =
        _budgets.value.firstOrNull {
            it.categoryId == categoryId && it.month == month && it.year == year
        }

    private fun rejectDuplicate(budget: Budget) {
        require(find(budget.categoryId, budget.month, budget.year)?.id == null ||
            find(budget.categoryId, budget.month, budget.year)?.id == budget.id) {
            "A budget already exists for this category and month."
        }
    }
}

class FakeUserPreferencesRepository : UserPreferencesRepository {

    private val _openingBalancePaise = MutableStateFlow<Long?>(null)
    private val _lastExportInfo = MutableStateFlow<LastExportInfo?>(null)
    private val _displayName = MutableStateFlow<String?>(null)
    private val _avatarPath = MutableStateFlow<String?>(null)
    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)

    override val openingBalancePaise: Flow<Long?> = _openingBalancePaise
    override val lastExportInfo: Flow<LastExportInfo?> = _lastExportInfo
    override val displayName: Flow<String?> = _displayName
    override val avatarPath: Flow<String?> = _avatarPath
    override val themeMode: Flow<ThemeMode> = _themeMode

    val savedValues = mutableListOf<Long?>()
    val savedDisplayNames = mutableListOf<String?>()
    val savedAvatarPaths = mutableListOf<String?>()
    val savedThemeModes = mutableListOf<ThemeMode>()
    var failOnSet = false
    var failNextSet = false
    var failOnSetLastExport = false

    fun seed(paise: Long?) {
        _openingBalancePaise.value = paise
    }

    fun seedProfile(name: String?, avatar: String? = null, mode: ThemeMode = ThemeMode.SYSTEM) {
        _displayName.value = name
        _avatarPath.value = avatar
        _themeMode.value = mode
    }

    override suspend fun setOpeningBalance(paise: Long?) {
        if (failOnSet) throw RuntimeException("Settings are unavailable")
        if (failNextSet) {
            failNextSet = false
            throw RuntimeException("Settings are temporarily unavailable")
        }
        savedValues += paise
        _openingBalancePaise.value = paise
    }

    override suspend fun setLastExportInfo(info: LastExportInfo?) {
        if (failOnSetLastExport) throw RuntimeException("Settings are unavailable")
        _lastExportInfo.value = info
    }

    override suspend fun setDisplayName(name: String?) {
        val cleaned = name?.trim()?.takeIf { it.isNotEmpty() }
        savedDisplayNames += cleaned
        _displayName.value = cleaned
    }

    override suspend fun setAvatarPath(path: String?) {
        savedAvatarPaths += path
        _avatarPath.value = path
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        savedThemeModes += mode
        _themeMode.value = mode
    }
}
