package com.zeni.app.presentation.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.graphics.ImageBitmap
import com.zeni.app.core.util.Formatters
import com.zeni.app.data.profile.ProfileImageStorage
import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.ProfileAvatarPreset
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.repository.BudgetRepository
import com.zeni.app.domain.repository.CategoryRepository
import com.zeni.app.domain.repository.TransactionRepository
import com.zeni.app.domain.repository.UserPreferencesRepository
import com.zeni.app.domain.usecase.FinancialCalculations
import com.zeni.app.domain.usecase.FinancialCalculations.CategorySpending
import com.zeni.app.domain.usecase.SafeToSpend
import com.zeni.app.domain.usecase.SafeToSpendCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth

data class DashboardUiState(
    val isLoading: Boolean = true,
    val selectedMonth: YearMonth = YearMonth.now(),
    val canNavigateNext: Boolean = false,
    val availableBalancePaise: Long = 0L,
    val openingBalancePaise: Long? = null,
    val monthlyOpeningBalancePaise: Long = 0L,
    val monthlyClosingBalancePaise: Long = 0L,
    val isFirstTrackedMonth: Boolean = true,
    val isBalanceBasedOnTransactionsOnly: Boolean = true,
    val monthlyIncomePaise: Long = 0L,
    val monthlyExpensePaise: Long = 0L,
    val netSavingsPaise: Long = 0L,
    val safeToSpend: SafeToSpend = SafeToSpend.notConfigured(0L),
    val categorySpending: List<CategorySpending> = emptyList(),
    val recentTransactions: List<Transaction> = emptyList(),
    val categories: List<Category> = emptyList(),
    val displayName: String? = null,
    val avatarBitmap: ImageBitmap? = null,
    val avatarPreset: ProfileAvatarPreset? = null,
    val error: String? = null,
)

class DashboardViewModel(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val budgetRepository: BudgetRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val imageStorage: ProfileImageStorage? = null,
) : ViewModel() {

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    private val _error = MutableStateFlow<String?>(null)
    private val _isSavingOpeningBalance = MutableStateFlow(false)
    private val _avatarBitmap = MutableStateFlow<ImageBitmap?>(null)

    private data class FinanceData(
        val transactions: List<Transaction>,
        val categories: List<Category>,
        val budgets: List<Budget>,
        val openingBalancePaise: Long?,
    )

    private data class ProfileData(
        val displayName: String?,
        val avatarBitmap: ImageBitmap?,
        val avatarPreset: ProfileAvatarPreset?,
    )

    private val financeData = combine(
        transactionRepository.observeTransactions().catch { throwable ->
            _error.value = "Unable to load transactions: ${throwable.message ?: "unknown error"}"
            emit(emptyList())
        },
        categoryRepository.observeCategories().catch { throwable ->
            _error.value = "Unable to load categories: ${throwable.message ?: "unknown error"}"
            emit(emptyList())
        },
        budgetRepository.observeBudgets().catch { throwable ->
            _error.value = "Unable to load budgets: ${throwable.message ?: "unknown error"}"
            emit(emptyList())
        },
        userPreferencesRepository.openingBalancePaise.catch { throwable ->
            _error.value = "Unable to load settings: ${throwable.message ?: "unknown error"}"
            emit(null)
        },
    ) { transactions, categories, budgets, openingBalancePaise ->
        FinanceData(transactions, categories, budgets, openingBalancePaise)
    }

    private val profileData = combine(
        userPreferencesRepository.displayName.catch { emit(null) },
        _avatarBitmap,
        userPreferencesRepository.avatarPreset.catch { emit(null) },
    ) { displayName, avatarBitmap, avatarPreset ->
        ProfileData(displayName, avatarBitmap, avatarPreset)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        financeData,
        profileData,
        _selectedMonth,
        _error,
    ) { data, profile, yearMonth, error ->
        val monthly = FinancialCalculations.monthlySummary(
            transactions = data.transactions,
            year = yearMonth.year,
            month = yearMonth.monthValue,
        )
        val monthlyBalance = FinancialCalculations.monthlyBalance(
            transactions = data.transactions,
            initialOpeningBalancePaise = data.openingBalancePaise,
            year = yearMonth.year,
            month = yearMonth.monthValue,
        )
        val balance = FinancialCalculations.availableBalance(data.transactions, data.openingBalancePaise)
        val safeToSpend = SafeToSpendCalculator.calculate(
            availablePaise = balance.availablePaise,
            budgets = data.budgets,
            categories = data.categories,
            transactions = data.transactions,
            month = yearMonth.monthValue,
            year = yearMonth.year,
        )

        DashboardUiState(
            isLoading = false,
            selectedMonth = yearMonth,
            canNavigateNext = yearMonth < YearMonth.now(),
            availableBalancePaise = balance.availablePaise,
            openingBalancePaise = balance.openingBalancePaise,
            monthlyOpeningBalancePaise = monthlyBalance.openingBalancePaise,
            monthlyClosingBalancePaise = monthlyBalance.closingBalancePaise,
            isFirstTrackedMonth = monthlyBalance.isFirstTrackedMonth,
            isBalanceBasedOnTransactionsOnly = balance.isBasedOnTransactionsOnly,
            monthlyIncomePaise = monthly.incomePaise,
            monthlyExpensePaise = monthly.expensePaise,
            netSavingsPaise = monthly.netSavingsPaise,
            safeToSpend = safeToSpend,
            categorySpending = FinancialCalculations.categorySpending(
                transactions = data.transactions,
                categories = data.categories,
                year = yearMonth.year,
                month = yearMonth.monthValue,
            ),
            recentTransactions = FinancialCalculations.recentTransactions(data.transactions),
            categories = data.categories,
            displayName = profile.displayName,
            avatarBitmap = profile.avatarBitmap,
            avatarPreset = profile.avatarPreset,
            error = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    init {
        viewModelScope.launch {
            userPreferencesRepository.avatarPath.catch { emit(null) }.collect { path ->
                _avatarBitmap.value = imageStorage?.load(path)
            }
        }
    }

    fun selectPreviousMonth() = _selectedMonth.update { it.minusMonths(1) }

    fun selectNextMonth() {
        if (_selectedMonth.value < YearMonth.now()) {
            _selectedMonth.update { it.plusMonths(1) }
        }
    }

    fun clearError() {
        _error.value = null
    }

    /**
     * Zero is a valid opening balance; negative values are not. Returns whether the input
     * was accepted so the dialog can stay open and show its inline error when it was not.
     */
    fun saveOpeningBalance(input: String): Boolean {
        val paise = Formatters.parseAmountToPaise(input, allowZero = true)
        if (paise == null) {
            _error.value = "Enter a valid opening balance (zero or more)."
            return false
        }
        persistOpeningBalance(paise)
        return true
    }

    fun clearOpeningBalance(): Boolean {
        persistOpeningBalance(null)
        return true
    }

    private fun persistOpeningBalance(paise: Long?) {
        if (!_isSavingOpeningBalance.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                userPreferencesRepository.setOpeningBalance(paise)
            } catch (e: Exception) {
                _error.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "Unable to save the opening balance. Please try again."
            } finally {
                _isSavingOpeningBalance.value = false
            }
        }
    }
}
