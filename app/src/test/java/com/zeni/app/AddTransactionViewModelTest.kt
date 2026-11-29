package com.zeni.app

import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.PaymentMethod
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.presentation.screens.addtransaction.AddTransactionEvent
import com.zeni.app.presentation.screens.addtransaction.AddTransactionViewModel
import com.zeni.app.presentation.screens.addtransaction.IncomeSources
import com.zeni.app.presentation.screens.addtransaction.TransactionForm
import com.zeni.app.presentation.screens.addtransaction.validateTransactionInput
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AddTransactionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val incomeCategory = Category(id = 1L, name = "Salary", icon = "wallet", type = TransactionType.INCOME)
    private val expenseCategory = Category(id = 2L, name = "Groceries", icon = "cart", type = TransactionType.EXPENSE)
    private val freelanceCategory = Category(id = 3L, name = "Freelance", icon = "laptop", type = TransactionType.INCOME)
    private val pocketMoneyCategory = Category(
        id = 4L,
        name = "Pocket Money",
        icon = "piggy",
        type = TransactionType.INCOME,
    )
    private val diningCategory = Category(
        id = 5L,
        name = "Food & Dining",
        icon = "restaurant",
        type = TransactionType.EXPENSE,
    )

    private fun categories(): FakeCategoryRepository =
        FakeCategoryRepository().apply {
            seed(incomeCategory, expenseCategory, freelanceCategory, pocketMoneyCategory, diningCategory)
        }

    private suspend fun validIncomeForm(viewModel: AddTransactionViewModel) {
        viewModel.onTypeChanged(TransactionType.INCOME)
        viewModel.onAmountChanged("1,250.50")
        viewModel.onCategorySelected(incomeCategory.id)
        viewModel.onDescriptionChanged("Monthly salary")
    }

    @Test
    fun addingIncomeSavesPositivePaiseAmount() = runTest {
        val transactions = FakeTransactionRepository()
        val viewModel = AddTransactionViewModel(transactions, categories())

        validIncomeForm(viewModel)
        viewModel.save()

        assertTrue(viewModel.events.first() is AddTransactionEvent.Saved)
        val saved = transactions.added.single()
        assertEquals(125_050L, saved.amount)
        assertEquals(TransactionType.INCOME, saved.type)
        assertEquals(incomeCategory.id, saved.categoryId)
        assertEquals("Monthly salary", saved.description)
        assertEquals(PaymentMethod.CASH.label, saved.paymentMethod)
        assertTrue(saved.createdAt > 0L)
    }

    @Test
    fun addingExpenseSavesNegativeFlowAsExpenseType() = runTest {
        val transactions = FakeTransactionRepository()
        val viewModel = AddTransactionViewModel(transactions, categories())

        viewModel.onTypeChanged(TransactionType.EXPENSE)
        viewModel.onAmountChanged("99.99")
        viewModel.onCategorySelected(expenseCategory.id)
        viewModel.onPaymentMethodChanged(PaymentMethod.UPI)
        viewModel.onDescriptionChanged("Weekly shop")
        viewModel.save()

        assertTrue(viewModel.events.first() is AddTransactionEvent.Saved)
        val saved = transactions.added.single()
        assertEquals(9_999L, saved.amount)
        assertEquals(TransactionType.EXPENSE, saved.type)
        assertEquals(PaymentMethod.UPI.label, saved.paymentMethod)
        assertEquals("Weekly shop", saved.description)
    }

    @Test
    fun optionalDescriptionFallsBackToCategoryName() = runTest {
        val transactions = FakeTransactionRepository()
        val viewModel = AddTransactionViewModel(transactions, categories())

        viewModel.onAmountChanged("50")
        viewModel.onCategorySelected(expenseCategory.id)
        viewModel.save()

        assertEquals(expenseCategory.name, transactions.added.single().description)
    }

    @Test
    fun editingTransactionUpdatesAllFieldsAndPreservesCreatedAt() = runTest {
        val original = Transaction(
            id = 7L,
            amount = 1_000L,
            type = TransactionType.EXPENSE,
            categoryId = expenseCategory.id,
            description = "Old description",
            date = 1_000L,
            paymentMethod = "Cash",
            createdAt = 100L,
            updatedAt = 100L,
        )
        val transactions = FakeTransactionRepository().apply { seed(original) }
        val viewModel = AddTransactionViewModel(transactions, categories())

        viewModel.loadTransaction(original.id)
        val loaded = viewModel.uiState.first { it.editingId == 7L && !it.isLoading }
        assertEquals("10.00", loaded.amountInput)
        assertEquals(TransactionType.EXPENSE, loaded.type)
        assertEquals(expenseCategory.id, loaded.selectedCategoryId)

        viewModel.onTypeChanged(TransactionType.INCOME)
        viewModel.onAmountChanged("2,000.25")
        viewModel.onCategorySelected(freelanceCategory.id)
        viewModel.onPaymentMethodChanged(PaymentMethod.BANK_TRANSFER)
        viewModel.onDateChanged(5_000L)
        viewModel.onDescriptionChanged("New description")
        viewModel.save()

        assertTrue(viewModel.events.first() is AddTransactionEvent.Saved)
        assertTrue(transactions.added.isEmpty())
        val saved = transactions.updated.single()
        assertEquals(7L, saved.id)
        assertEquals(200_025L, saved.amount)
        assertEquals(TransactionType.INCOME, saved.type)
        assertEquals(freelanceCategory.id, saved.categoryId)
        assertEquals(PaymentMethod.BANK_TRANSFER.label, saved.paymentMethod)
        assertEquals(5_000L, saved.date)
        assertEquals("New description", saved.description)
        assertEquals(100L, saved.createdAt)
        assertTrue(saved.updatedAt > 100L)
    }

    @Test
    fun deletingTransactionRemovesIt() = runTest {
        val original = Transaction(
            id = 9L,
            amount = 2_500L,
            type = TransactionType.EXPENSE,
            categoryId = expenseCategory.id,
            description = "Coffee",
            date = 2_000L,
            paymentMethod = "Card",
        )
        val transactions = FakeTransactionRepository().apply { seed(original) }
        val viewModel = AddTransactionViewModel(transactions, categories())

        viewModel.loadTransaction(9L)
        viewModel.uiState.first { it.editingId == 9L && !it.isLoading }
        viewModel.delete()

        assertEquals(AddTransactionEvent.Deleted, viewModel.events.first())
        assertEquals(9L, transactions.deleted.single().id)
        assertTrue(transactions.added.isEmpty())
    }

    @Test
    fun mismatchedCategoryIsRejectedWithoutSaving() = runTest {
        val transactions = FakeTransactionRepository()
        val viewModel = AddTransactionViewModel(transactions, categories())

        viewModel.onTypeChanged(TransactionType.INCOME)
        viewModel.onAmountChanged("500")
        viewModel.onCategorySelected(expenseCategory.id)
        viewModel.save()

        assertTrue(transactions.added.isEmpty())
        assertNotNull(viewModel.uiState.first().errors.category)
        assertTrue(viewModel.events.first() is AddTransactionEvent.Error)
    }

    @Test
    fun missingCategoryIsRejected() = runTest {
        val transactions = FakeTransactionRepository()
        val viewModel = AddTransactionViewModel(transactions, categories())

        viewModel.onAmountChanged("500")
        viewModel.save()

        assertTrue(transactions.added.isEmpty())
        assertEquals("Select a category.", viewModel.uiState.first().errors.category)
    }

    @Test
    fun amountValidationRejectsZeroNegativeAndMalformedValues() {
        listOf("", "0", "-50", "abc", "1.234", "12,00,000.999").forEach { input ->
            val result = validateTransactionInput(
                form = TransactionForm(
                    type = TransactionType.EXPENSE,
                    amountInput = input,
                    selectedCategoryId = expenseCategory.id,
                ),
                categories = listOf(expenseCategory),
            )
            assertNotNull("Expected an amount error for '$input'", result.errors.amount)
            assertNull(result.valid)
        }

        val valid = validateTransactionInput(
            form = TransactionForm(
                type = TransactionType.EXPENSE,
                amountInput = "₹ 1,234.56",
                selectedCategoryId = expenseCategory.id,
            ),
            categories = listOf(expenseCategory),
        )
        assertNull(valid.errors.amount)
        assertEquals(123_456L, valid.valid?.amount)
    }

    @Test
    fun typeAndCategoryValidationRejectInvalidSelections() {
        val missingType = validateTransactionInput(
            form = TransactionForm(
                type = null,
                amountInput = "100",
                selectedCategoryId = expenseCategory.id,
            ),
            categories = listOf(expenseCategory),
        )
        assertNotNull(missingType.errors.type)
        assertNull(missingType.valid)

        val unknownCategory = validateTransactionInput(
            form = TransactionForm(amountInput = "100", selectedCategoryId = 999L),
            categories = listOf(expenseCategory),
        )
        assertNotNull(unknownCategory.errors.category)
        assertNull(unknownCategory.valid)

        val archived = expenseCategory.copy(id = 10L, isArchived = true)
        val archivedCategory = validateTransactionInput(
            form = TransactionForm(amountInput = "100", selectedCategoryId = archived.id),
            categories = listOf(archived),
        )
        assertNotNull(archivedCategory.errors.category)
        assertNull(archivedCategory.valid)
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun duplicateSubmissionIsPrevented() = runTest {
        val gate = CompletableDeferred<Unit>()
        val transactions = FakeTransactionRepository().apply { beforeAdd = { gate.await() } }
        val viewModel = AddTransactionViewModel(transactions, categories())

        validIncomeForm(viewModel)
        viewModel.save()
        viewModel.save()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, transactions.added.size)
    }

    @Test
    fun databaseFailureIsReportedWithoutCrashing() = runTest {
        val transactions = FakeTransactionRepository().apply { failOnAdd = true }
        val viewModel = AddTransactionViewModel(transactions, categories())

        validIncomeForm(viewModel)
        viewModel.save()

        val event = viewModel.events.first()
        assertTrue(event is AddTransactionEvent.Error)
        assertEquals("Database is unavailable", (event as AddTransactionEvent.Error).message)
        assertEquals("Database is unavailable", viewModel.uiState.first().errors.general)
        assertFalse(viewModel.uiState.first().isSaving)
        assertTrue(transactions.added.isEmpty())
    }

    @Test
    fun categoryLoadFailureIsReportedAndStopsLoading() = runTest {
        val categories = categories().apply { failOnObserve = true }
        val viewModel = AddTransactionViewModel(FakeTransactionRepository(), categories)

        val state = viewModel.uiState.first { !it.isLoading }

        assertNotNull(state.errors.general)
        assertTrue(state.errors.general!!.contains("Categories are unavailable"))
        assertTrue(state.categories.isEmpty())
        assertFalse(state.isSaving)
    }

    @Test
    fun pocketMoneyCanBeSelectedAsTheIncomeSource() = runTest {
        val transactions = FakeTransactionRepository()
        val viewModel = AddTransactionViewModel(transactions, categories())

        viewModel.onTypeChanged(TransactionType.INCOME)
        viewModel.onAmountChanged("1,000")
        viewModel.onCategorySelected(pocketMoneyCategory.id)
        viewModel.save()

        assertTrue(viewModel.events.first() is AddTransactionEvent.Saved)
        val saved = transactions.added.single()
        assertEquals(TransactionType.INCOME, saved.type)
        assertEquals(pocketMoneyCategory.id, saved.categoryId)
        assertEquals("Pocket Money", saved.description)
    }

    @Test
    fun incomeSourcesKeepPocketMoneyFirstAndPreserveCustomCategories() {
        val custom = Category(5L, "Allowance", "gift", TransactionType.INCOME)
        val ordered = IncomeSources.ordered(
            listOf(custom, incomeCategory, freelanceCategory, pocketMoneyCategory),
        )

        assertEquals(
            listOf(pocketMoneyCategory.id, incomeCategory.id, freelanceCategory.id, custom.id),
            ordered.map { it.id },
        )
        assertNotNull(IncomeSources.infoFor(pocketMoneyCategory))
    }

    @Test
    fun customExpenseCategoryIsCreatedSelectedAndSaved() = runTest {
        val transactions = FakeTransactionRepository()
        val categoryRepo = categories()
        val viewModel = AddTransactionViewModel(transactions, categoryRepo)

        viewModel.openCustomCategoryDialog()
        viewModel.onCustomCategoryNameChanged("  Pets  ")
        viewModel.saveCustomCategory()

        val state = viewModel.uiState.first { !it.isLoading }
        assertFalse(state.showCustomCategoryDialog)
        val created = state.categories.firstOrNull { it.name == "Pets" }
        assertNotNull(created)
        assertEquals(created!!.id, state.selectedCategoryId)

        viewModel.onAmountChanged("450")
        viewModel.save()

        assertTrue(viewModel.events.first() is AddTransactionEvent.Saved)
        assertEquals(created.id, transactions.added.single().categoryId)
    }

    @Test
    fun customIncomeCategoryIsCreatedAndSelected() = runTest {
        val transactions = FakeTransactionRepository()
        val categoryRepo = categories()
        val viewModel = AddTransactionViewModel(transactions, categoryRepo)

        viewModel.onTypeChanged(TransactionType.INCOME)
        viewModel.openCustomCategoryDialog()
        viewModel.onCustomCategoryNameChanged("Dividends")
        viewModel.saveCustomCategory()

        val state = viewModel.uiState.first { !it.isLoading }
        val created = state.categories.firstOrNull { it.name == "Dividends" }
        assertNotNull(created)
        assertEquals(TransactionType.INCOME, created!!.type)
        assertEquals(created.id, state.selectedCategoryId)
    }

    @Test
    fun duplicateAndBlankCustomCategoryNamesAreRejected() = runTest {
        val categoryRepo = categories()
        val viewModel = AddTransactionViewModel(FakeTransactionRepository(), categoryRepo)

        viewModel.openCustomCategoryDialog()
        viewModel.onCustomCategoryNameChanged("   ")
        viewModel.saveCustomCategory()
        assertNotNull(viewModel.uiState.first().customCategoryError)

        viewModel.onCustomCategoryNameChanged("  food & dining ")
        viewModel.saveCustomCategory()
        val errorState = viewModel.uiState.first()
        assertNotNull(errorState.customCategoryError)
        assertTrue(errorState.showCustomCategoryDialog)
    }
}
