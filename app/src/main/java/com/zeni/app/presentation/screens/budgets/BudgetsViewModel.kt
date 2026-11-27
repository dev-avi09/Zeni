package com.zeni.app.presentation.screens.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zeni.app.core.util.Formatters
import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.repository.BudgetRepository
import com.zeni.app.domain.repository.CategoryRepository
import com.zeni.app.domain.repository.TransactionRepository
import com.zeni.app.domain.usecase.CalculateBudgetUsage
import com.zeni.app.domain.usecase.CalculateBudgetUsage.BudgetSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.time.YearMonth

data class BudgetsUiState(
    val isLoading: Boolean = true,
    val selectedMonth: YearMonth = YearMonth.now(),
    val canNavigateNext: Boolean = false,
    val summary: BudgetSummary = BudgetSummary(
        month = YearMonth.now().monthValue,
        year = YearMonth.now().year,
    ),
    /** Active expense categories, plus the editing category if it is archived. */
    val categoryOptions: List<Category> = emptyList(),
    /** null = closed; id == 0L = new budget; id > 0L = editing an existing budget. */
    val editingBudget: Budget? = null,
    val isSaving: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetsViewModel(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val budgetRepository: BudgetRepository,
) : ViewModel() {

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    private val _editingBudget = MutableStateFlow<Budget?>(null)
    private val _isSaving = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)
    private val _message = MutableStateFlow<String?>(null)

    private val transactionsFlow = transactionRepository.observeTransactions()
        .catch { throwable ->
            reportFlowError("transactions", throwable)
            emit(emptyList())
        }

    private val categoriesFlow = categoryRepository.observeCategories()
        .catch { throwable ->
            reportFlowError("categories", throwable)
            emit(emptyList())
        }

    private val summaryFlow: Flow<BudgetSummary> = _selectedMonth.flatMapLatest { month ->
        combine(
            transactionsFlow,
            budgetRepository.observeBudgetsForMonth(month.monthValue, month.year)
                .catch { throwable ->
                    reportFlowError("budgets", throwable)
                    emit(emptyList())
                },
            categoriesFlow,
        ) { transactions, budgets, categories ->
            CalculateBudgetUsage.budgetUsage(
                budgets = budgets,
                categories = categories,
                transactions = transactions,
                month = month.monthValue,
                year = month.year,
            )
        }
    }

    private data class BaseState(
        val summary: BudgetSummary,
        val categories: List<Category>,
        val selectedMonth: YearMonth,
        val editingBudget: Budget?,
    )

    private val baseState = combine(
        summaryFlow,
        categoriesFlow,
        _selectedMonth,
        _editingBudget,
    ) { summary, categories, month, editingBudget ->
        BaseState(summary, categories, month, editingBudget)
    }

    val uiState: StateFlow<BudgetsUiState> = combine(
        baseState,
        _isSaving,
        _error,
        _message,
    ) { state, isSaving, error, message ->
        val options = state.categories
            .filter { it.type == TransactionType.EXPENSE && !it.isArchived }
            .toMutableList()
        val editingCategory = state.categories.firstOrNull { it.id == state.editingBudget?.categoryId }
        if (editingCategory != null &&
            editingCategory.type == TransactionType.EXPENSE &&
            editingCategory.isArchived &&
            options.none { it.id == editingCategory.id }
        ) {
            options += editingCategory
        }

        BudgetsUiState(
            isLoading = false,
            selectedMonth = state.selectedMonth,
            canNavigateNext = state.selectedMonth < YearMonth.now(),
            summary = state.summary,
            categoryOptions = options.sortedBy { it.name },
            editingBudget = state.editingBudget,
            isSaving = isSaving,
            error = error,
            message = message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BudgetsUiState(),
    )

    fun selectPreviousMonth() {
        _selectedMonth.update { it.minusMonths(1) }
        _editingBudget.value = null
    }

    fun selectNextMonth() {
        if (_selectedMonth.value < YearMonth.now()) {
            _selectedMonth.update { it.plusMonths(1) }
            _editingBudget.value = null
        }
    }

    fun beginCreateBudget() {
        if (_isSaving.value) return
        val month = _selectedMonth.value
        _editingBudget.value = Budget(
            categoryId = 0L,
            amount = 0L,
            month = month.monthValue,
            year = month.year,
        )
    }

    fun beginEditBudget(budget: Budget) {
        if (_isSaving.value) return
        _editingBudget.value = budget
    }

    fun dismissEditor() {
        _editingBudget.value = null
    }

    fun saveBudget(categoryId: Long, amountInput: String) {
        val editing = _editingBudget.value ?: return
        val amount = Formatters.parseAmountToPaise(amountInput, allowZero = true)
        when {
            amount == null -> {
                _error.value = "Enter a valid budget amount (zero or more)."
                return
            }
            categoryId <= 0L -> {
                _error.value = "Select an expense category."
                return
            }
            !_isSaving.compareAndSet(false, true) -> return
        }

        val month = _selectedMonth.value
        viewModelScope.launch {
            try {
                val category = categoryRepository.getCategory(categoryId)
                if (category == null || category.type != TransactionType.EXPENSE) {
                    _error.value = "Select an expense category."
                    return@launch
                }

                val existing = budgetRepository.getBudget(categoryId, month.monthValue, month.year)
                if (existing != null && existing.id != editing.id) {
                    _error.value = "A budget already exists for this category in the selected month."
                    return@launch
                }

                if (editing.id == 0L) {
                    budgetRepository.saveBudget(
                        Budget(
                            categoryId = categoryId,
                            amount = amount,
                            month = month.monthValue,
                            year = month.year,
                        ),
                    )
                    _message.value = "Budget saved"
                } else {
                    budgetRepository.updateBudget(
                        editing.copy(
                            categoryId = categoryId,
                            amount = amount,
                            month = month.monthValue,
                            year = month.year,
                        ),
                    )
                    _message.value = "Budget updated"
                }
                _editingBudget.value = null
            } catch (e: Exception) {
                _error.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "Unable to save the budget. Please try again."
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun deleteBudget(budget: Budget) {
        if (!_isSaving.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                budgetRepository.deleteBudget(budget)
                _message.value = "Budget deleted"
            } catch (e: Exception) {
                _error.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "Unable to delete the budget. Please try again."
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun clearMessage() {
        _message.value = null
    }

    private fun reportFlowError(source: String, throwable: Throwable) {
        _error.value = "Unable to load $source: ${throwable.message ?: "unknown error"}"
    }
}
