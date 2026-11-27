package com.zeni.app.presentation.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zeni.app.R
import com.zeni.app.core.util.Formatters
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.usecase.FinancialCalculations.CategorySpending
import com.zeni.app.presentation.components.CategoryIcon
import com.zeni.app.presentation.components.EmptyState
import com.zeni.app.presentation.components.ProfileAvatar
import com.zeni.app.presentation.components.ReportDonutChart
import com.zeni.app.presentation.components.ReportDonutEntry
import com.zeni.app.presentation.components.TransactionItem
import com.zeni.app.presentation.components.reportChartColors
import com.zeni.app.presentation.theme.expense
import com.zeni.app.presentation.theme.income
import com.zeni.app.presentation.theme.primaryInk
import java.time.format.DateTimeFormatter

/** The Home greeting uses only the first word of the locally stored name. */
internal fun firstNameOf(displayName: String?): String? =
    displayName?.trim()?.split(Regex("\\s+"))?.firstOrNull()?.takeIf { it.isNotEmpty() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onViewAllTransactions: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showOpeningBalanceDialog by remember { mutableStateOf(false) }
    var showQuickAdd by remember { mutableStateOf(false) }
    var profileMenuExpanded by remember { mutableStateOf(false) }

    state.error?.let { error ->
        LaunchedEffect(error) {
            snackbarHostState.showSnackbar(error)
            viewModel.clearError()
        }
    }

    val firstName = firstNameOf(state.displayName)
    val greeting = if (firstName == null) {
        stringResource(R.string.hallo_there)
    } else {
        stringResource(R.string.hallo_name, firstName)
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showQuickAdd = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primaryInk,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.quick_add),
                )
            }
        },
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 88.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "greeting") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                text = stringResource(R.string.home_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        Box {
                            ProfileAvatar(
                                imageBitmap = state.avatarBitmap,
                                displayName = state.displayName,
                                avatarPreset = state.avatarPreset,
                                contentDescription = stringResource(R.string.open_profile),
                                onClick = { profileMenuExpanded = true },
                            )
                            DropdownMenu(
                                expanded = profileMenuExpanded,
                                onDismissRequest = { profileMenuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.profile)) },
                                    onClick = {
                                        profileMenuExpanded = false
                                        onOpenProfile()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.settings)) },
                                    onClick = {
                                        profileMenuExpanded = false
                                        onOpenSettings()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.change_profile_picture)) },
                                    onClick = {
                                        profileMenuExpanded = false
                                        onOpenProfile()
                                    },
                                )
                            }
                        }
                    }
                }

                item(key = "month") {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        IconButton(onClick = viewModel::selectPreviousMonth) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.previous_month),
                            )
                        }
                        Text(
                            text = state.selectedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        IconButton(
                            onClick = viewModel::selectNextMonth,
                            enabled = state.canNavigateNext,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = stringResource(R.string.next_month),
                            )
                        }
                    }
                }

                item(key = "balance") {
                    val balance = Formatters.formatCurrency(state.availableBalancePaise)
                    val detail = if (state.isBalanceBasedOnTransactionsOnly) {
                        stringResource(R.string.balance_transactions_only)
                    } else {
                        stringResource(
                            R.string.balance_with_opening,
                            Formatters.formatCurrency(state.openingBalancePaise ?: 0L),
                        )
                    }
                    val allTimeNote = stringResource(R.string.balance_all_time)
                    val balanceDescription = "${stringResource(R.string.available_balance)}, " +
                        "$balance. $detail $allTimeNote"
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .semantics(mergeDescendants = true) {
                                contentDescription = balanceDescription
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.available_balance),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(
                                    onClick = { showOpeningBalanceDialog = true },
                                    modifier = Modifier.heightIn(min = 44.dp),
                                ) {
                                    Text(stringResource(R.string.opening_balance_action))
                                }
                            }
                            Text(
                                text = balance,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                            Text(
                                text = allTimeNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }

                item(key = "monthly") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = stringResource(R.string.month_at_a_glance),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.monthly_income),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = Formatters.formatCurrency(state.monthlyIncomePaise),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.income,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.monthly_expenses),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = Formatters.formatCurrency(state.monthlyExpensePaise),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.expense,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                            }
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(vertical = 14.dp),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.net_savings),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = Formatters.formatCurrency(state.netSavingsPaise),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (state.netSavingsPaise >= 0L) {
                                        MaterialTheme.colorScheme.income
                                    } else {
                                        MaterialTheme.colorScheme.expense
                                    },
                                )
                            }
                        }
                    }
                }

                item(key = "spending") {
                    SpendingOverviewCard(spending = state.categorySpending)
                }

                item(key = "recent") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.recent_transactions),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                TextButton(
                                    onClick = onViewAllTransactions,
                                    modifier = Modifier.heightIn(min = 44.dp),
                                ) {
                                    Text(stringResource(R.string.view_all))
                                }
                            }
                            if (state.recentTransactions.isEmpty()) {
                                EmptyState(
                                    title = stringResource(R.string.no_transactions_title),
                                    message = stringResource(R.string.no_transactions_message),
                                    action = {
                                        TextButton(
                                            onClick = { showQuickAdd = true },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text(stringResource(R.string.quick_add))
                                        }
                                    },
                                )
                            } else {
                                state.recentTransactions.forEach { transaction ->
                                    TransactionItem(
                                        transaction = transaction,
                                        category = state.categories.firstOrNull { it.id == transaction.categoryId },
                                        onClick = { onEditTransaction(transaction.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickAdd) {
        ModalBottomSheet(onDismissRequest = { showQuickAdd = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.quick_add),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(R.string.quick_add_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                QuickAddChoice(
                    label = stringResource(R.string.add_expense),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    onClick = {
                        showQuickAdd = false
                        onAddExpense()
                    },
                )
                QuickAddChoice(
                    label = stringResource(R.string.add_income),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    onClick = {
                        showQuickAdd = false
                        onAddIncome()
                    },
                )
            }
        }
    }

    if (showOpeningBalanceDialog) {
        OpeningBalanceDialog(
            currentPaise = state.openingBalancePaise,
            onDismiss = { showOpeningBalanceDialog = false },
            onSave = { input ->
                if (viewModel.saveOpeningBalance(input)) {
                    showOpeningBalanceDialog = false
                }
            },
            onClear = {
                if (viewModel.clearOpeningBalance()) {
                    showOpeningBalanceDialog = false
                }
            },
        )
    }
}

@Composable
private fun QuickAddChoice(
    label: String,
    containerColor: Color,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun SpendingOverviewCard(spending: List<CategorySpending>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = stringResource(R.string.spending_overview),
                style = MaterialTheme.typography.titleMedium,
            )
            if (spending.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_expenses_this_month),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp),
                )
            } else {
                val colors = reportChartColors()
                val entries = spending.mapIndexed { index, item ->
                    ReportDonutEntry(
                        label = item.name,
                        value = item.amountPaise,
                        color = colors[index % colors.size],
                    )
                }
                val chartDescription = stringResource(
                    R.string.chart_summary,
                    entries.joinToString("; ") { "${it.label}: ${Formatters.formatCurrency(it.value)}" },
                )
                ReportDonutChart(
                    entries = entries,
                    centerLabel = stringResource(R.string.report_total),
                    chartDescription = chartDescription,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 10.dp),
                )
                spending.take(5).forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(colors[index % colors.size]),
                        )
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = Formatters.formatPercentage(item.percentageBasisPoints),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = Formatters.formatCurrency(item.amountPaise),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OpeningBalanceDialog(
    currentPaise: Long?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onClear: () -> Unit,
) {
    var input by remember {
        mutableStateOf(currentPaise?.let(Formatters::formatAmountInput).orEmpty())
    }
    val focusManager = LocalFocusManager.current
    val invalidInput = Formatters.parseAmountToPaise(input, allowZero = true) == null
    val errorMessage = stringResource(R.string.invalid_opening_balance)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.opening_balance)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.opening_balance_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(stringResource(R.string.opening_balance_field)) },
                    prefix = { Text("\u20B9") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    isError = invalidInput,
                    supportingText = if (invalidInput) {
                        { Text(errorMessage, color = MaterialTheme.colorScheme.error) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                )
                TextButton(
                    onClick = onClear,
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.clear))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(input) },
                enabled = !invalidInput,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
