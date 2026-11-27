package com.zeni.app.presentation.screens.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zeni.app.core.util.Formatters
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.repository.CategoryRepository
import com.zeni.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class TransactionFilters(
    val query: String = "",
    val type: TransactionType? = null,
    val categoryId: Long? = null,
    /** Inclusive lower bound in milliseconds. */
    val startDate: Long? = null,
    /** Inclusive upper bound in milliseconds. */
    val endDate: Long? = null,
) {
    val isActive: Boolean
        get() = query.isNotBlank() || type != null || categoryId != null || startDate != null || endDate != null
}

data class TransactionDayGroup(
    val dateMillis: Long,
    val label: String,
    val transactions: List<Transaction>,
    val incomePaise: Long,
    val expensePaise: Long,
)

data class TransactionsUiState(
    val isLoading: Boolean = true,
    val transactions: List<Transaction> = emptyList(),
    val groups: List<TransactionDayGroup> = emptyList(),
    val categories: List<Category> = emptyList(),
    /** Includes archived categories so historical transactions keep their original label. */
    val allCategories: List<Category> = emptyList(),
    val filters: TransactionFilters = TransactionFilters(),
    val error: String? = null,
    val isDeleting: Boolean = false,
)

/** Pure filtering used by history and by the unit tests. */
internal fun filterTransactions(
    transactions: List<Transaction>,
    categories: List<Category>,
    filters: TransactionFilters,
): List<Transaction> {
    val query = filters.query.trim().lowercase(Locale.getDefault())
    val categoryNames = categories.associateBy { it.id }

    return transactions
        .asSequence()
        .filter { transaction ->
            val categoryName = categoryNames[transaction.categoryId]?.name.orEmpty()
            (filters.type == null || transaction.type == filters.type) &&
                (filters.categoryId == null || transaction.categoryId == filters.categoryId) &&
                (filters.startDate == null || transaction.date >= filters.startDate) &&
                (filters.endDate == null || transaction.date <= filters.endDate) &&
                (query.isEmpty() ||
                    transaction.description.contains(query, ignoreCase = true) ||
                    categoryName.contains(query, ignoreCase = true))
        }
        .sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id })
        .toList()
}

/** Groups an already-sorted list into newest-first day sections. */
internal fun groupTransactionsByDate(transactions: List<Transaction>): List<TransactionDayGroup> =
    transactions
        .groupBy { Formatters.startOfDay(it.date) }
        .toSortedMap(compareByDescending { it })
        .map { (day, items) ->
            TransactionDayGroup(
                dateMillis = day,
                label = Formatters.formatDay(day),
                transactions = items,
                incomePaise = items.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                expensePaise = items.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
            )
        }

private fun <T> Flow<List<T>>.recoverList(onError: (Throwable) -> Unit): Flow<List<T>> =
    catch { throwable ->
        onError(throwable)
        emit(emptyList())
    }

class TransactionsViewModel(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
) : ViewModel() {

    private val _filters = MutableStateFlow(TransactionFilters())
    private val _error = MutableStateFlow<String?>(null)
    private val _isDeleting = MutableStateFlow(false)

    val uiState: StateFlow<TransactionsUiState> = combine(
        transactionRepository.observeTransactions().recoverList { throwable ->
            _error.value = "Unable to load transactions: ${throwable.message ?: "unknown error"}"
        },
        categoryRepository.observeCategories().recoverList { throwable ->
            _error.value = "Unable to load categories: ${throwable.message ?: "unknown error"}"
        },
        _filters,
        _error,
        _isDeleting,
    ) { transactions, categories, filters, error, deleting ->
        val filtered = filterTransactions(transactions, categories, filters)
        val visibleCategories = categories
            .filter { category -> !category.isArchived || category.id == filters.categoryId }
            .sortedBy { it.name }

        TransactionsUiState(
            isLoading = false,
            transactions = filtered,
            groups = groupTransactionsByDate(filtered),
            categories = visibleCategories,
            allCategories = categories.sortedBy { it.name },
            filters = filters,
            error = error,
            isDeleting = deleting,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionsUiState(),
    )

    fun onQueryChanged(query: String) = _filters.update { it.copy(query = query) }

    fun onTypeFilterChanged(type: TransactionType?) = _filters.update { it.copy(type = type) }

    fun onCategoryFilterChanged(categoryId: Long?) = _filters.update { it.copy(categoryId = categoryId) }

    fun onDateRangeChanged(startDate: Long?, endDate: Long?) =
        _filters.update { it.copy(startDate = startDate, endDate = endDate) }

    fun clearFilters() {
        _filters.value = TransactionFilters()
    }

    fun clearError() {
        _error.value = null
    }

    fun deleteTransaction(transaction: Transaction) {
        if (!_isDeleting.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                transactionRepository.deleteTransaction(transaction)
            } catch (e: Exception) {
                _error.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "Unable to delete the transaction. Please try again."
            } finally {
                _isDeleting.value = false
            }
        }
    }
}
