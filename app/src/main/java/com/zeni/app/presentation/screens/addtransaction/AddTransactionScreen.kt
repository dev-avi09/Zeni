package com.zeni.app.presentation.screens.addtransaction

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zeni.app.R
import com.zeni.app.core.util.CategoryIcons
import com.zeni.app.core.util.Formatters
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.PaymentMethod
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.presentation.components.Stage3CategoryBadge
import com.zeni.app.presentation.components.Stage3CategoryChoiceChip
import com.zeni.app.presentation.components.Stage3ChoiceChip
import com.zeni.app.presentation.components.Stage3FieldLabel
import com.zeni.app.presentation.components.Stage3Panel
import com.zeni.app.presentation.components.Stage3PrimaryButton
import com.zeni.app.presentation.components.Stage3TextField
import com.zeni.app.presentation.components.Stage3TileShape
import com.zeni.app.presentation.components.ZeniTopBar
import com.zeni.app.presentation.theme.DeepForest
import com.zeni.app.presentation.theme.Lavender
import com.zeni.app.presentation.theme.LimeGreen
import com.zeni.app.presentation.theme.primaryInk

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    viewModel: AddTransactionViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    appSnackbarHostState: SnackbarHostState? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val localSnackbarHostState = remember { SnackbarHostState() }
    // A shared host survives popBackStack, so confirmation is not lost to navigation.
    val snackbarHostState = appSnackbarHostState ?: localSnackbarHostState
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var hasNavigated by rememberSaveable { mutableStateOf(false) }

    val savedMessage = stringResource(R.string.transaction_saved)
    val updatedMessage = stringResource(R.string.transaction_updated)
    val deletedMessage = stringResource(R.string.transaction_deleted)

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is AddTransactionEvent.Saved -> {
                    if (!hasNavigated) {
                        hasNavigated = true
                        onNavigateBack()
                    }
                    snackbarHostState.showSnackbar(
                        if (state.isEditing) updatedMessage else savedMessage,
                    )
                }

                AddTransactionEvent.Deleted -> {
                    if (!hasNavigated) {
                        hasNavigated = true
                        onNavigateBack()
                    }
                    snackbarHostState.showSnackbar(deletedMessage)
                }

                is AddTransactionEvent.Error -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ZeniTopBar(
                title = stringResource(
                    if (state.isEditing) R.string.edit_transaction_title else R.string.add_transaction_title,
                ),
                canNavigateBack = true,
                onNavigateBack = onNavigateBack,
                actions = {
                    if (state.isEditing) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.delete_transaction),
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = {
            if (appSnackbarHostState == null) {
                SnackbarHost(localSnackbarHostState)
            }
        },
        bottomBar = {
            Stage3PrimaryButton(
                text = stringResource(
                    if (state.isSaving) R.string.saving else R.string.save_transaction,
                ),
                onClick = viewModel::save,
                enabled = !state.isLoading && !state.isSaving && !state.isDeleting,
                loading = state.isSaving,
                leadingIcon = if (state.isSaving) {
                    null
                } else {
                    { Icon(imageVector = Icons.Filled.Check, contentDescription = null) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            )
        },
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = LimeGreen)
            }
        } else {
            val selectedCategory = state.categories.firstOrNull { it.id == state.selectedCategoryId }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(
                    text = stringResource(R.string.add_transaction_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Stage3Panel(contentPadding = 18.dp) {
                    Stage3FieldLabel(stringResource(R.string.transaction_type))
                    Row(
                        modifier = Modifier.padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Stage3ChoiceChip(
                            label = stringResource(R.string.income),
                            selected = state.type == TransactionType.INCOME,
                            onClick = { viewModel.onTypeChanged(TransactionType.INCOME) },
                        )
                        Stage3ChoiceChip(
                            label = stringResource(R.string.expense),
                            selected = state.type == TransactionType.EXPENSE,
                            onClick = { viewModel.onTypeChanged(TransactionType.EXPENSE) },
                        )
                    }
                    state.errors.type?.let { FieldError(it, modifier = Modifier.padding(top = 8.dp)) }
                    state.errors.general?.let { FieldError(it, modifier = Modifier.padding(top = 8.dp)) }

                    Stage3FieldLabel(
                        text = stringResource(R.string.amount_label),
                        modifier = Modifier.padding(top = 20.dp),
                    )
                    Stage3TextField(
                        value = state.amountInput,
                        onValueChange = viewModel::onAmountChanged,
                        modifier = Modifier.padding(top = 8.dp),
                        textStyle = MaterialTheme.typography.displaySmall,
                        singleLine = true,
                        prefix = {
                            Text(
                                text = "\u20B9",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primaryInk,
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        isError = state.errors.amount != null,
                        supportingText = state.errors.amount?.let { error ->
                            { FieldError(error) }
                        },
                    )
                }

                Stage3Panel(contentPadding = 18.dp) {
                    if (state.type == TransactionType.INCOME) {
                        Stage3FieldLabel(stringResource(R.string.where_money_from))
                        IncomeSourcePicker(
                            categories = IncomeSources.ordered(state.categories),
                            selectedCategoryId = state.selectedCategoryId,
                            onSelect = viewModel::onCategorySelected,
                            onAddCustomCategory = viewModel::openCustomCategoryDialog,
                            error = state.errors.category,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    } else {
                        Stage3FieldLabel(stringResource(R.string.category_label))
                        LazyRow(
                            modifier = Modifier.padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.categories, key = { it.id }) { category ->
                                Stage3CategoryChoiceChip(
                                    label = category.name,
                                    icon = category.icon,
                                    type = TransactionType.EXPENSE,
                                    selected = state.selectedCategoryId == category.id,
                                    onClick = { viewModel.onCategorySelected(category.id) },
                                )
                            }
                            item(key = "add_custom_category") {
                                Stage3ChoiceChip(
                                    label = stringResource(R.string.add_custom_category),
                                    selected = false,
                                    onClick = viewModel::openCustomCategoryDialog,
                                )
                            }
                        }
                        if (state.categories.isNotEmpty()) {
                            val selectedLabel = selectedCategory?.name
                                ?: stringResource(R.string.select_category)
                            Text(
                                text = stringResource(R.string.selected_category, selectedLabel),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                        state.errors.category?.let {
                            FieldError(it, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }

                Stage3Panel(contentPadding = 18.dp) {
                    Stage3FieldLabel(stringResource(R.string.payment_method))
                    LazyRow(
                        modifier = Modifier.padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(PaymentMethod.entries) { method ->
                            Stage3ChoiceChip(
                                label = method.label,
                                selected = state.paymentMethod == method,
                                onClick = { viewModel.onPaymentMethodChanged(method) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(paymentContainer(method)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = paymentGlyph(method),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepForest,
                                        )
                                    }
                                },
                            )
                        }
                    }

                    val formattedDate = Formatters.formatDate(state.dateMillis)
                    val dateDescription = stringResource(R.string.date_label, formattedDate)
                    Stage3FieldLabel(
                        text = stringResource(R.string.date_title),
                        modifier = Modifier.padding(top = 20.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(Stage3TileShape)
                            .border(
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                Stage3TileShape,
                            )
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { showDatePicker = true }
                            .heightIn(min = 64.dp)
                            .padding(horizontal = 16.dp)
                            .semantics {
                                contentDescription = dateDescription
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Lavender),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DateRange,
                                contentDescription = null,
                                tint = DeepForest,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    Stage3FieldLabel(
                        text = stringResource(R.string.description_label),
                        modifier = Modifier.padding(top = 20.dp),
                    )
                    Stage3TextField(
                        value = state.description,
                        onValueChange = viewModel::onDescriptionChanged,
                        modifier = Modifier.padding(top = 8.dp),
                        singleLine = false,
                        minLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = Formatters.startOfDay(state.dateMillis),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let(viewModel::onDateChanged)
                        showDatePicker = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primaryInk,
                    ),
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primaryInk,
                    ),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (state.showCustomCategoryDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!state.isCreatingCategory) viewModel.dismissCustomCategoryDialog()
            },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            title = {
                Text(
                    text = stringResource(R.string.custom_category_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Stage3FieldLabel(stringResource(R.string.custom_category_name_label))
                    Stage3TextField(
                        value = state.customCategoryName,
                        onValueChange = viewModel::onCustomCategoryNameChanged,
                        placeholder = stringResource(R.string.custom_category_name_hint),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = { viewModel.saveCustomCategory() },
                        ),
                        isError = state.customCategoryError != null,
                        supportingText = state.customCategoryError?.let { error ->
                            { FieldError(error) }
                        },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::saveCustomCategory,
                    enabled = !state.isCreatingCategory,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primaryInk,
                    ),
                ) {
                    Text(stringResource(R.string.custom_category_add))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissCustomCategoryDialog,
                    enabled = !state.isCreatingCategory,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primaryInk,
                    ),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            title = {
                Text(
                    text = stringResource(R.string.delete_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = { Text(stringResource(R.string.delete_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.delete()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primaryInk,
                    ),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun IncomeSourcePicker(
    categories: List<Category>,
    selectedCategoryId: Long?,
    onSelect: (Long) -> Unit,
    onAddCustomCategory: () -> Unit,
    error: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (categories.isNotEmpty()) {
            categories.forEachIndexed { index, category ->
                val info = IncomeSources.infoFor(category)
                val label = info?.labelRes?.let { stringResource(it) } ?: category.name
                val description = info?.descriptionRes?.let { stringResource(it) }
                    ?: stringResource(R.string.custom_category_income_description)
                val selected = selectedCategoryId == category.id
                val contentColor = if (selected) DeepForest else MaterialTheme.colorScheme.onSurface

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) LimeGreen else MaterialTheme.colorScheme.surface)
                        .clickable { onSelect(category.id) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Stage3CategoryBadge(
                        icon = info?.icon ?: category.icon,
                        name = label,
                        type = TransactionType.INCOME,
                        size = 40.dp,
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor,
                        )
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selected) {
                                DeepForest
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    if (selected) {
                        Spacer(modifier = Modifier.size(8.dp))
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = DeepForest,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (index < categories.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surface)
                .clickable(onClick = onAddCustomCategory)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Stage3CategoryBadge(
                icon = "plus",
                name = stringResource(R.string.add_custom_category),
                type = TransactionType.INCOME,
                size = 40.dp,
            )
            Spacer(modifier = Modifier.size(12.dp))
            Text(
                text = stringResource(R.string.add_custom_category),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primaryInk,
            )
        }
        error?.let { FieldError(it, modifier = Modifier.padding(top = 4.dp)) }
    }
}

@Composable
private fun paymentContainer(method: PaymentMethod): androidx.compose.ui.graphics.Color =
    when (method) {
        PaymentMethod.CASH -> LimeGreen
        PaymentMethod.UPI -> Lavender
        PaymentMethod.CARD -> androidx.compose.ui.graphics.Color(0xFFDCE6F2)
        PaymentMethod.BANK_TRANSFER -> androidx.compose.ui.graphics.Color(0xFFF1D9CF)
        PaymentMethod.OTHER -> androidx.compose.ui.graphics.Color(0xFFEFE1B8)
    }

private fun paymentGlyph(method: PaymentMethod): String = when (method) {
    PaymentMethod.CASH -> "\u20B9"
    PaymentMethod.UPI -> "U"
    PaymentMethod.CARD -> "▣"
    PaymentMethod.BANK_TRANSFER -> "→"
    PaymentMethod.OTHER -> "•"
}

@Composable
private fun FieldError(
    message: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = message,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        modifier = modifier,
    )
}
