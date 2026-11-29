package com.zeni.app.presentation.screens.budgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zeni.app.R
import com.zeni.app.core.util.CategoryIcons
import com.zeni.app.core.util.Formatters
import com.zeni.app.domain.model.Budget
import com.zeni.app.domain.model.Category
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.usecase.CalculateBudgetUsage.BudgetStatus
import com.zeni.app.domain.usecase.CalculateBudgetUsage.BudgetSummary
import com.zeni.app.domain.usecase.CalculateBudgetUsage.CategoryBudgetUsage
import com.zeni.app.presentation.components.EmptyState
import com.zeni.app.presentation.components.Stage3CategoryBadge
import com.zeni.app.presentation.components.Stage3Header
import com.zeni.app.presentation.components.Stage3Panel
import com.zeni.app.presentation.components.Stage3PeriodStrip
import com.zeni.app.presentation.components.Stage3Pill
import com.zeni.app.presentation.components.Stage3ProgressBar
import com.zeni.app.presentation.components.Stage3SectionTitle
import com.zeni.app.presentation.components.Stage3StatTile
import com.zeni.app.presentation.components.Stage3TileShape
import com.zeni.app.presentation.components.Stage3Tone
import com.zeni.app.presentation.components.ZeniTopBar
import com.zeni.app.presentation.theme.LimeGreen
import com.zeni.app.presentation.theme.expense
import com.zeni.app.presentation.theme.income
import com.zeni.app.presentation.theme.primaryInk
import com.zeni.app.presentation.theme.warning
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@Composable
fun BudgetsScreen(
    viewModel: BudgetsViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var budgetToDelete by remember { mutableStateOf<Budget?>(null) }

    state.error?.let { error ->
        LaunchedEffect(error) {
            snackbarHostState.showSnackbar(error)
            viewModel.clearError()
        }
    }
    state.message?.let { message ->
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ZeniTopBar(
                title = stringResource(R.string.budgets_title),
                actions = {
                    TextButton(
                        onClick = viewModel::beginCreateBudget,
                        enabled = !state.isSaving,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.add_budget),
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = innerPadding.calculateTopPadding() + 16.dp,
                    bottom = innerPadding.calculateBottomPadding() + 88.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "month") {
                    Stage3PeriodStrip(
                        label = state.selectedMonth.format(
                            DateTimeFormatter.ofPattern("MMMM yyyy"),
                        ),
                        previousDescription = stringResource(R.string.previous_month),
                        nextDescription = stringResource(R.string.next_month),
                        canNavigateNext = state.canNavigateNext,
                        onPrevious = viewModel::selectPreviousMonth,
                        onNext = viewModel::selectNextMonth,
                    )
                }

                item(key = "summary") {
                    BudgetSummaryPanel(summary = state.summary)
                }

                item(key = "category_header") {
                    Stage3SectionTitle(
                        title = stringResource(R.string.category_budgets),
                    )
                }

                if (state.summary.items.isEmpty()) {
                    item(key = "empty") {
                        Stage3Panel {
                            EmptyState(
                                title = stringResource(R.string.no_budgets_title),
                                message = stringResource(R.string.no_budgets_message),
                            )
                        }
                    }
                } else {
                    items(items = state.summary.items, key = { it.budget.id }) { item ->
                        BudgetCard(
                            item = item,
                            isSaving = state.isSaving,
                            onEdit = { viewModel.beginEditBudget(item.budget) },
                            onDelete = { budgetToDelete = item.budget },
                        )
                    }
                }
            }
        }
    }

    state.editingBudget?.let { editing ->
        key(editing.id) {
            BudgetEditorDialog(
                categories = state.categoryOptions,
                initialCategoryId = editing.categoryId,
                initialAmountPaise = editing.amount,
                isSaving = state.isSaving,
                error = state.error,
                onDismiss = viewModel::dismissEditor,
                onSave = viewModel::saveBudget,
            )
        }
    }

    budgetToDelete?.let { budget ->
        AlertDialog(
            onDismissRequest = { budgetToDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.delete_budget_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = { Text(stringResource(R.string.delete_budget_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        budgetToDelete = null
                        viewModel.deleteBudget(budget)
                    },
                    enabled = !state.isSaving,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { budgetToDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun BudgetSummaryPanel(summary: BudgetSummary) {
    Stage3Panel {
        Stage3Header(
            title = stringResource(R.string.total_monthly_budget),
            caption = stringResource(R.string.budgets_subtitle),
            action = {
                Stage3Pill(
                    text = statusLabel(summary.status),
                    tone = stage3Tone(summary.status),
                )
            },
        )
        Text(
            text = Formatters.formatCurrency(summary.totalBudgetPaise),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 14.dp),
        )
        Text(
            text = stringResource(
                R.string.budget_utilization,
                formatUtilization(summary.utilizationBasisPoints),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        Stage3ProgressBar(
            utilizationBasisPoints = summary.utilizationBasisPoints,
            status = summary.status,
            modifier = Modifier.padding(top = 14.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(top = 18.dp),
        ) {
            Stage3StatTile(
                label = stringResource(R.string.budgeted_spending),
                value = Formatters.formatCurrency(summary.totalSpentPaise),
                valueColor = MaterialTheme.colorScheme.expense,
                modifier = Modifier.weight(1f),
            )
            Stage3StatTile(
                label = stringResource(R.string.remaining_budget),
                value = Formatters.formatCurrency(summary.remainingPaise),
                valueColor = if (summary.remainingPaise >= 0L) {
                    MaterialTheme.colorScheme.income
                } else {
                    MaterialTheme.colorScheme.expense
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BudgetCard(
    item: CategoryBudgetUsage,
    isSaving: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Stage3Panel(contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Stage3CategoryBadge(
                icon = item.categoryIcon,
                name = item.categoryName,
                type = TransactionType.EXPENSE,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            ) {
                Text(
                    text = item.categoryName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.isArchived) {
                    Text(
                        text = stringResource(R.string.budget_archived),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onEdit, enabled = !isSaving) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.edit_budget),
                )
            }
            IconButton(onClick = onDelete, enabled = !isSaving) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.delete_budget),
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 14.dp),
        ) {
            Text(
                text = Formatters.formatCurrency(item.budget.amount),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Stage3Pill(
                text = statusLabel(item.status),
                tone = stage3Tone(item.status),
            )
        }
        Text(
            text = stringResource(
                R.string.budget_spent_of,
                Formatters.formatCurrency(item.spentPaise),
                Formatters.formatCurrency(item.budget.amount),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
        Stage3ProgressBar(
            utilizationBasisPoints = item.utilizationBasisPoints,
            status = item.status,
            modifier = Modifier.padding(top = 10.dp),
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(top = 10.dp),
        ) {
            Text(
                text = formatUtilization(item.utilizationBasisPoints),
                style = MaterialTheme.typography.labelMedium,
                color = statusColor(item.status),
            )
            Text(
                text = remainingLabel(item.remainingPaise),
                style = MaterialTheme.typography.labelMedium,
                color = statusColor(item.status),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BudgetEditorDialog(
    categories: List<Category>,
    initialCategoryId: Long,
    initialAmountPaise: Long,
    isSaving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (Long, String) -> Unit,
) {
    var selectedCategoryId by remember { mutableStateOf(initialCategoryId) }
    var amountInput by remember {
        mutableStateOf(Formatters.formatAmountInput(initialAmountPaise))
    }
    var expanded by remember { mutableStateOf(false) }
    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
    val focusManager = LocalFocusManager.current
    // Zero is a valid budget and is accepted by BudgetsViewModel; keep the editor in sync.
    val amountInvalid = Formatters.parseAmountToPaise(amountInput, allowZero = true) == null
    val categoryInvalid = selectedCategory == null

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(
                text = stringResource(
                    if (initialCategoryId == 0L) R.string.add_budget else R.string.edit_budget,
                ),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { if (!isSaving) expanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedCategory?.let { "${CategoryIcons.glyph(it.icon)}  ${it.name}" }.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.category_label)) },
                        placeholder = { Text(stringResource(R.string.select_category)) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                        },
                        enabled = !isSaving,
                        shape = Stage3TileShape,
                        isError = error != null && categoryInvalid,
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                    ) {
                        if (categories.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.no_categories_available)) },
                                onClick = { expanded = false },
                                enabled = false,
                            )
                        }
                        categories.forEach { category ->
                            DropdownMenuItem(
                                text = {
                                    Text("${CategoryIcons.glyph(category.icon)}  ${category.name}")
                                },
                                onClick = {
                                    selectedCategoryId = category.id
                                    expanded = false
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it },
                    label = { Text(stringResource(R.string.monthly_budget_amount)) },
                    prefix = { Text("\u20B9") },
                    singleLine = true,
                    enabled = !isSaving,
                    shape = Stage3TileShape,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    isError = error != null && amountInvalid,
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.expense,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(selectedCategoryId, amountInput) },
                enabled = !isSaving,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun formatUtilization(basisPoints: Int): String =
    if (basisPoints == Int.MAX_VALUE) {
        stringResource(R.string.budget_not_applicable)
    } else {
        Formatters.formatPercentage(basisPoints)
    }

@Composable
private fun statusLabel(status: BudgetStatus): String = stringResource(
    when (status) {
        BudgetStatus.NORMAL -> R.string.budget_normal
        BudgetStatus.WARNING -> R.string.budget_warning
        BudgetStatus.EXCEEDED -> R.string.budget_exceeded
    },
)

@Composable
private fun stage3Tone(status: BudgetStatus): Stage3Tone = when (status) {
    BudgetStatus.NORMAL -> Stage3Tone.POSITIVE
    BudgetStatus.WARNING -> Stage3Tone.CAUTION
    BudgetStatus.EXCEEDED -> Stage3Tone.NEGATIVE
}

@Composable
private fun statusColor(status: BudgetStatus) = when (status) {
    BudgetStatus.NORMAL -> MaterialTheme.colorScheme.primaryInk
    BudgetStatus.WARNING -> MaterialTheme.colorScheme.warning
    BudgetStatus.EXCEEDED -> MaterialTheme.colorScheme.error
}

@Composable
private fun remainingLabel(remainingPaise: Long): String {
    val magnitude = if (remainingPaise == Long.MIN_VALUE) Long.MAX_VALUE else abs(remainingPaise)
    return if (remainingPaise >= 0L) {
        stringResource(R.string.budget_remaining, Formatters.formatCurrency(remainingPaise))
    } else {
        stringResource(R.string.budget_over_by, Formatters.formatCurrency(magnitude))
    }
}
