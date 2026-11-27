package com.zeni.app.presentation.screens.addtransaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zeni.app.core.util.Formatters
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.PaymentMethod
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.repository.CategoryRepository
import com.zeni.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Editable fields of the add/edit form. Money is only parsed when the form is saved. */
internal data class TransactionForm(
    val editingId: Long = 0L,
    val createdAt: Long = 0L,
    val type: TransactionType? = TransactionType.EXPENSE,
    val amountInput: String = "",
    val selectedCategoryId: Long? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val dateMillis: Long = System.currentTimeMillis(),
    val description: String = "",
)

data class FormErrors(
    val type: String? = null,
    val amount: String? = null,
    val category: String? = null,
    val general: String? = null,
) {
    val hasErrors: Boolean
        get() = type != null || amount != null || category != null || general != null
}

data class AddTransactionUiState(
    val isEditing: Boolean = false,
    val editingId: Long = 0L,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountInput: String = "",
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Long? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val dateMillis: Long = System.currentTimeMillis(),
    val description: String = "",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val errors: FormErrors = FormErrors(),
)

sealed interface AddTransactionEvent {
    data class Saved(val transactionId: Long) : AddTransactionEvent
    data object Deleted : AddTransactionEvent
    data class Error(val message: String) : AddTransactionEvent
}

internal data class ValidTransactionInput(val amount: Long, val category: Category)

internal data class ValidationResult(
    val errors: FormErrors,
    val valid: ValidTransactionInput? = null,
)

/** Pure validation shared by the form and its unit tests. */
internal fun validateTransactionInput(
    form: TransactionForm,
    categories: List<Category>,
): ValidationResult {
    var errors = FormErrors()

    if (form.type == null) {
        errors = errors.copy(type = "Select Income or Expense.")
    }

    val amount = Formatters.parseAmountToPaise(form.amountInput)
    if (amount == null) {
        errors = errors.copy(amount = "Enter an amount greater than zero.")
    }

    val selectedCategory = categories.firstOrNull { it.id == form.selectedCategoryId }
    val categoryError = when {
        form.selectedCategoryId == null -> "Select a category."
        selectedCategory == null -> "Select a valid category."
        form.type != null && selectedCategory.type != form.type ->
            "This category does not match the selected transaction type."

        selectedCategory.isArchived && form.editingId == 0L ->
            "This category is archived. Choose another one."

        else -> null
    }
    if (categoryError != null) {
        errors = errors.copy(category = categoryError)
    }

    val valid = if (errors.hasErrors || form.type == null || amount == null || selectedCategory == null) {
        null
    } else {
        ValidTransactionInput(amount = amount, category = selectedCategory)
    }
    return ValidationResult(errors = errors, valid = valid)
}

class AddTransactionViewModel(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    initialType: TransactionType = TransactionType.EXPENSE,
) : ViewModel() {

    private val _form = MutableStateFlow(TransactionForm(type = initialType))
    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    private val _isLoading = MutableStateFlow(true)
    private val _isSaving = MutableStateFlow(false)
    private val _isDeleting = MutableStateFlow(false)
    private val _errors = MutableStateFlow(FormErrors())
    // Replay the latest event so a collector that starts just after a save still sees it.
    private val _events = MutableSharedFlow<AddTransactionEvent>(
        replay = 1,
        extraBufferCapacity = 4,
    )

    private val formAndCategories = combine(_form, _categories) { form, categories ->
        form to categories
    }

    val uiState: StateFlow<AddTransactionUiState> = combine(
        formAndCategories,
        _isLoading,
        _isSaving,
        _isDeleting,
        _errors,
    ) { (form, categories), loading, saving, deleting, errors ->
        AddTransactionUiState(
            isEditing = form.editingId != 0L,
            editingId = form.editingId,
            type = form.type ?: TransactionType.EXPENSE,
            amountInput = form.amountInput,
            categories = categories.filter { category ->
                category.type == form.type &&
                    (!category.isArchived || category.id == form.selectedCategoryId)
            },
            selectedCategoryId = form.selectedCategoryId,
            paymentMethod = form.paymentMethod,
            dateMillis = form.dateMillis,
            description = form.description,
            isLoading = loading,
            isSaving = saving,
            isDeleting = deleting,
            errors = errors,
        )
    }.stateIn(
        scope = viewModelScope,
        started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000),
        initialValue = AddTransactionUiState(),
    )

    val events: SharedFlow<AddTransactionEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            try {
                categoryRepository.observeCategories().collect { categories ->
                    _categories.value = categories
                    _isLoading.value = false
                }
            } catch (error: Exception) {
                _errors.value = _errors.value.copy(
                    general = error.message?.takeIf { it.isNotBlank() }
                        ?: "Unable to load categories. Please try again.",
                )
            } finally {
                // A failed collection must not leave the form spinning forever.
                _isLoading.value = false
            }
        }
    }

    fun loadTransaction(transactionId: Long) {
        if (transactionId <= 0L) return
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val transaction = transactionRepository.getTransaction(transactionId)
                if (transaction == null) {
                    _events.emit(AddTransactionEvent.Error("That transaction could not be found."))
                } else {
                    _form.value = TransactionForm(
                        editingId = transaction.id,
                        createdAt = transaction.createdAt,
                        type = transaction.type,
                        amountInput = Formatters.formatAmountInput(transaction.amount),
                        selectedCategoryId = transaction.categoryId,
                        paymentMethod = PaymentMethod.from(transaction.paymentMethod),
                        dateMillis = transaction.date,
                        description = transaction.description,
                    )
                    _errors.value = FormErrors()
                }
            } catch (e: Exception) {
                _events.emit(AddTransactionEvent.Error(e.message ?: "Unable to open the transaction."))
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun onTypeChanged(type: TransactionType) {
        _form.update { current ->
            val categoryStillMatches = current.selectedCategoryId?.let { id ->
                _categories.value.firstOrNull { it.id == id }?.type == type
            } ?: false
            current.copy(
                type = type,
                selectedCategoryId = if (categoryStillMatches) current.selectedCategoryId else null,
            )
        }
        _errors.value = FormErrors()
    }

    fun onAmountChanged(amount: String) {
        _form.update { it.copy(amountInput = amount) }
        _errors.value = _errors.value.copy(amount = null, general = null)
    }

    fun onCategorySelected(categoryId: Long) {
        _form.update { it.copy(selectedCategoryId = categoryId) }
        _errors.value = _errors.value.copy(category = null, general = null)
    }

    fun onPaymentMethodChanged(method: PaymentMethod) {
        _form.update { it.copy(paymentMethod = method) }
    }

    fun onDateChanged(dateMillis: Long) {
        _form.update { it.copy(dateMillis = dateMillis) }
    }

    fun onDescriptionChanged(description: String) {
        _form.update { it.copy(description = description) }
    }

    fun clearError() {
        _errors.value = FormErrors()
    }

    /**
     * Saves or updates the transaction. The compareAndSet guard means two rapid taps
     * (or two coroutines) can never persist the same transaction twice.
     */
    fun save() {
        if (!_isSaving.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                val form = _form.value
                val result = validateTransactionInput(form, _categories.value)
                if (result.valid == null) {
                    _errors.value = result.errors
                    _events.emit(AddTransactionEvent.Error("Please correct the highlighted fields."))
                    return@launch
                }

                val now = System.currentTimeMillis()
                val transaction = Transaction(
                    id = form.editingId,
                    amount = result.valid.amount,
                    type = form.type!!,
                    categoryId = result.valid.category.id,
                    description = form.description.trim().ifBlank { result.valid.category.name },
                    date = form.dateMillis,
                    paymentMethod = form.paymentMethod.label,
                    createdAt = if (form.createdAt > 0L) form.createdAt else now,
                    updatedAt = now,
                )

                if (form.editingId == 0L) {
                    val id = transactionRepository.addTransaction(transaction)
                    _events.emit(AddTransactionEvent.Saved(id))
                } else {
                    transactionRepository.updateTransaction(transaction)
                    _events.emit(AddTransactionEvent.Saved(form.editingId))
                }
                _errors.value = FormErrors()
            } catch (e: Exception) {
                val message = e.message?.takeIf { it.isNotBlank() }
                    ?: "Unable to save the transaction. Please try again."
                _errors.value = FormErrors(general = message)
                _events.emit(AddTransactionEvent.Error(message))
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun delete() {
        val id = _form.value.editingId
        if (id <= 0L || !_isDeleting.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                val transaction = transactionRepository.getTransaction(id)
                if (transaction == null) {
                    _events.emit(AddTransactionEvent.Error("That transaction is already gone."))
                } else {
                    transactionRepository.deleteTransaction(transaction)
                    _events.emit(AddTransactionEvent.Deleted)
                }
            } catch (e: Exception) {
                val message = e.message?.takeIf { it.isNotBlank() }
                    ?: "Unable to delete the transaction. Please try again."
                _errors.value = FormErrors(general = message)
                _events.emit(AddTransactionEvent.Error(message))
            } finally {
                _isDeleting.value = false
            }
        }
    }
}
