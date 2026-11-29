package com.zeni.app.presentation.screens.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zeni.app.R
import com.zeni.app.core.util.Formatters
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.PaymentMethod
import com.zeni.app.domain.model.Transaction
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.presentation.components.EmptyState
import com.zeni.app.presentation.components.Stage3CategoryBadge
import com.zeni.app.presentation.components.Stage3ChoiceChip
import com.zeni.app.presentation.components.Stage3Header
import com.zeni.app.presentation.components.Stage3Panel
import com.zeni.app.presentation.components.Stage3PanelShape
import com.zeni.app.presentation.components.ZeniTopBar
import com.zeni.app.presentation.theme.DeepForest
import com.zeni.app.presentation.theme.LimeGreen
import com.zeni.app.presentation.theme.expense
import com.zeni.app.presentation.theme.income
import com.zeni.app.presentation.theme.primaryInk

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    viewModel: TransactionsViewModel,
    onAddTransaction: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDelete by remember { mutableStateOf<Transaction?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    state.error?.let { error ->
        LaunchedEffect(error) {
            snackbarHostState.showSnackbar(error)
            viewModel.clearError()
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ZeniTopBar(
                title = stringResource(R.string.transactions_title),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTransaction,
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                containerColor = LimeGreen,
                contentColor = DeepForest,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.add_transaction),
                    modifier = Modifier.size(26.dp),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Stage3Panel(contentPadding = 16.dp) {
                Stage3Header(
                    title = stringResource(R.string.transactions_title),
                    caption = stringResource(R.string.history_subtitle),
                )
                OutlinedTextField(
                    value = state.filters.query,
                    onValueChange = viewModel::onQueryChanged,
                    label = { Text(stringResource(R.string.search_transactions)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (state.filters.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onQueryChanged("") }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.clear_search),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = Stage3PanelShape,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    Stage3ChoiceChip(
                        label = stringResource(R.string.all),
                        selected = state.filters.type == null,
                        onClick = { viewModel.onTypeFilterChanged(null) },
                        modifier = Modifier.weight(1f),
                    )
                    Stage3ChoiceChip(
                        label = stringResource(R.string.income),
                        selected = state.filters.type == TransactionType.INCOME,
                        onClick = { viewModel.onTypeFilterChanged(TransactionType.INCOME) },
                        modifier = Modifier.weight(1f),
                    )
                    Stage3ChoiceChip(
                        label = stringResource(R.string.expense),
                        selected = state.filters.type == TransactionType.EXPENSE,
                        onClick = { viewModel.onTypeFilterChanged(TransactionType.EXPENSE) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 10.dp),
                ) {
                    val selectedCategory = state.categories
                        .firstOrNull { it.id == state.filters.categoryId }

                    ExposedDropdownMenuBox(
                        expanded = categoryExpanded,
                        onExpandedChange = { categoryExpanded = it },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = selectedCategory?.name.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.filter_by_category)) },
                            placeholder = { Text(stringResource(R.string.all_categories)) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded)
                            },
                            shape = Stage3PanelShape,
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = categoryExpanded,
                            onDismissRequest = { categoryExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.all_categories)) },
                                onClick = {
                                    viewModel.onCategoryFilterChanged(null)
                                    categoryExpanded = false
                                },
                            )
                            state.categories.forEach { category ->
                                DropdownMenuItem(
                                    text = { Text(category.name) },
                                    onClick = {
                                        viewModel.onCategoryFilterChanged(category.id)
                                        categoryExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DateRange,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = dateRangeLabel(state),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (state.filters.isActive) {
                            IconButton(onClick = viewModel::clearFilters) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.clear_filters),
                                )
                            }
                        }
                    }
                }
            }

            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = LimeGreen)
                    }
                }

                state.groups.isEmpty() -> {
                    val isFiltering = state.filters.isActive
                    Box(modifier = Modifier.weight(1f)) {
                        Stage3Panel {
                            EmptyState(
                                title = stringResource(
                                    if (isFiltering) R.string.no_results_title else R.string.no_transactions_title,
                                ),
                                message = stringResource(
                                    if (isFiltering) R.string.no_results_message else R.string.no_transactions_message,
                                ),
                                action = {
                                    TextButton(
                                        onClick = if (isFiltering) {
                                            viewModel::clearFilters
                                        } else {
                                            onAddTransaction
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text(
                                            stringResource(
                                                if (isFiltering) R.string.clear_filters else R.string.add_transaction,
                                            ),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }

                else -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(Stage3PanelShape)
                            .border(
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                Stage3PanelShape,
                            )
                            .background(MaterialTheme.colorScheme.surface),
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = 4.dp,
                                bottom = 88.dp,
                            ),
                        ) {
                            state.groups.forEach { group ->
                                item(key = "header_${group.dateMillis}") {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = group.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primaryInk,
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.day_summary,
                                                Formatters.formatCurrency(group.incomePaise),
                                                Formatters.formatCurrency(group.expensePaise),
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                items(
                                    items = group.transactions,
                                    key = { it.id },
                                ) { transaction ->
                                    HistoryTransactionRow(
                                        transaction = transaction,
                                        category = state.allCategories
                                            .firstOrNull { it.id == transaction.categoryId },
                                        onClick = { onEditTransaction(transaction.id) },
                                        onDelete = { pendingDelete = transaction },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { transaction ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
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
                        viewModel.deleteTransaction(transaction)
                        pendingDelete = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showDatePicker) {
        val dateRangePickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = state.filters.startDate,
            initialSelectedEndDateMillis = state.filters.endDate,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val start = dateRangePickerState.selectedStartDateMillis
                            ?.let { Formatters.millisToLocalDate(it) }
                            ?.let(Formatters::dateToMillis)
                        val end = dateRangePickerState.selectedEndDateMillis
                            ?.let { Formatters.millisToLocalDate(it).plusDays(1) }
                            ?.let(Formatters::dateToMillis)
                            ?.minus(1)
                        viewModel.onDateRangeChanged(start, end)
                        showDatePicker = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            DateRangePicker(state = dateRangePickerState)
        }
    }
}

@Composable
private fun dateRangeLabel(state: TransactionsUiState): String {
    val start = state.filters.startDate
    val end = state.filters.endDate
    return if (start != null && end != null) {
        stringResource(
            R.string.date_range,
            Formatters.formatDate(start),
            Formatters.formatDate(end),
        )
    } else {
        stringResource(R.string.filter_by_date)
    }
}

@Composable
private fun HistoryTransactionRow(
    transaction: Transaction,
    category: Category?,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val isIncome = transaction.type == TransactionType.INCOME
    val categoryName = category?.name ?: stringResource(R.string.uncategorised)
    val amountColor = if (isIncome) {
        MaterialTheme.colorScheme.income
    } else {
        MaterialTheme.colorScheme.expense
    }
    val amountPrefix = if (isIncome) "+" else "\u2212"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, onClickLabel = stringResource(R.string.edit_transaction))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Stage3CategoryBadge(
                icon = category?.icon.orEmpty(),
                name = categoryName,
                type = transaction.type,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            ) {
                Text(
                    text = categoryName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (transaction.description.isNotBlank() && transaction.description != categoryName) {
                    Text(
                        text = transaction.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = Formatters.formatDate(transaction.date),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = amountPrefix + Formatters.formatCurrency(transaction.amount),
                    style = MaterialTheme.typography.titleMedium,
                    color = amountColor,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = PaymentMethod.from(transaction.paymentMethod).label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.delete_transaction),
                )
            }
        }
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        )
    }
}
