package com.zeni.app.presentation.screens.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.repository.BudgetRepository
import com.zeni.app.domain.repository.CategoryRepository
import com.zeni.app.domain.repository.TransactionRepository
import com.zeni.app.domain.repository.UserPreferencesRepository
import com.zeni.app.domain.usecase.FinancialReports
import com.zeni.app.domain.usecase.FinancialReports.HistoricalReport
import com.zeni.app.domain.usecase.FinancialReports.MonthlyReport
import com.zeni.app.domain.usecase.FinancialReports.WeeklyReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth

enum class ReportTab {
    WEEKLY,
    MONTHLY,
    TRENDS,
}

data class ReportsUiState(
    val isLoading: Boolean = true,
    val selectedTab: ReportTab = ReportTab.WEEKLY,
    val selectedWeekStart: LocalDate = FinancialReports.startOfWeek(LocalDate.now()),
    val selectedMonth: YearMonth = YearMonth.now(),
    val canNavigateNextWeek: Boolean = false,
    val canNavigateNextMonth: Boolean = false,
    val weeklyReport: WeeklyReport? = null,
    val monthlyReport: MonthlyReport? = null,
    val historicalReport: HistoricalReport? = null,
    /** Income-source filter; null includes every transaction. */
    val selectedIncomeCategoryId: Long? = null,
    val incomeCategories: List<Category> = emptyList(),
    /** Observed only to show that reports ignore the opening balance. */
    val openingBalancePaise: Long? = null,
    val error: String? = null,
)

/**
 * Builds all three reports from the same reactive source data. The opening balance flow is
 * observed for the UI note but is deliberately never passed to a report calculation.
 */
class ReportsViewModel(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val budgetRepository: BudgetRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(ReportTab.WEEKLY)
    private val _selectedWeekStart = MutableStateFlow(FinancialReports.startOfWeek(LocalDate.now()))
    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    private val _selectedIncomeCategoryId = MutableStateFlow<Long?>(null)
    private val _error = MutableStateFlow<String?>(null)

    private data class ReportData(
        val transactions: List<Transaction>,
        val categories: List<Category>,
        val budgets: List<Budget>,
        val openingBalancePaise: Long?,
    )

    private data class Selection(
        val tab: ReportTab,
        val weekStart: LocalDate,
        val month: YearMonth,
        val incomeCategoryId: Long?,
    )

    private val reportData = combine(
        transactionRepository.observeTransactions().catch { throwable ->
            reportFlowError("transactions", throwable)
            emit(emptyList())
        },
        categoryRepository.observeCategories().catch { throwable ->
            reportFlowError("categories", throwable)
            emit(emptyList())
        },
        budgetRepository.observeBudgets().catch { throwable ->
            reportFlowError("budgets", throwable)
            emit(emptyList())
        },
        userPreferencesRepository.openingBalancePaise.catch { throwable ->
            reportFlowError("settings", throwable)
            emit(null)
        },
    ) { transactions, categories, budgets, openingBalancePaise ->
        ReportData(transactions, categories, budgets, openingBalancePaise)
    }

    private val selection = combine(
        _selectedTab,
        _selectedWeekStart,
        _selectedMonth,
        _selectedIncomeCategoryId,
    ) { tab, weekStart, month, incomeCategoryId ->
        Selection(tab, weekStart, month, incomeCategoryId)
    }

    val uiState: StateFlow<ReportsUiState> = combine(
        reportData,
        selection,
        _error,
    ) { data, selected, error ->
        val reportTransactions = selected.incomeCategoryId?.let { categoryId ->
            data.transactions.filter { it.categoryId == categoryId }
        } ?: data.transactions
        val incomeCategories = data.categories
            .filter { it.type == TransactionType.INCOME &&
                (!it.isArchived || it.id == selected.incomeCategoryId) }
            .sortedBy { it.name }

        ReportsUiState(
            isLoading = false,
            selectedTab = selected.tab,
            selectedWeekStart = selected.weekStart,
            selectedMonth = selected.month,
            canNavigateNextWeek = selected.weekStart < FinancialReports.startOfWeek(LocalDate.now()),
            canNavigateNextMonth = selected.month < YearMonth.now(),
            weeklyReport = FinancialReports.weeklyReport(
                transactions = reportTransactions,
                categories = data.categories,
                weekStart = selected.weekStart,
            ),
            monthlyReport = FinancialReports.monthlyReport(
                transactions = reportTransactions,
                categories = data.categories,
                budgets = data.budgets,
                month = selected.month,
            ),
            historicalReport = FinancialReports.historicalReport(
                transactions = reportTransactions,
                categories = data.categories,
                endMonth = selected.month,
            ),
            selectedIncomeCategoryId = selected.incomeCategoryId,
            incomeCategories = incomeCategories,
            openingBalancePaise = data.openingBalancePaise,
            error = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportsUiState(),
    )

    fun selectTab(tab: ReportTab) {
        _selectedTab.value = tab
    }

    fun selectIncomeCategory(categoryId: Long?) {
        _selectedIncomeCategoryId.value = categoryId
    }

    fun selectPreviousWeek() = _selectedWeekStart.update { it.minusWeeks(1) }

    fun selectNextWeek() {
        if (_selectedWeekStart.value < FinancialReports.startOfWeek(LocalDate.now())) {
            _selectedWeekStart.update { it.plusWeeks(1) }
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

    private fun reportFlowError(source: String, throwable: Throwable) {
        _error.value = "Unable to load $source: ${throwable.message ?: "unknown error"}"
    }
}
