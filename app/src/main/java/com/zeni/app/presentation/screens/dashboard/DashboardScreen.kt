package com.zeni.app.presentation.screens.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.zeni.app.presentation.components.CategoryIcon
import com.zeni.app.presentation.components.EmptyState
import com.zeni.app.presentation.components.SummaryCard
import com.zeni.app.presentation.components.TransactionItem
import com.zeni.app.presentation.components.ZeniTopBar
import com.zeni.app.presentation.theme.expense
import com.zeni.app.presentation.theme.income
import java.time.format.DateTimeFormatter

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onAddExpense: () -> Unit,
    onAddIncome: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onViewAllTransactions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showOpeningBalanceDialog by remember { mutableStateOf(false) }

    state.error?.let { error ->
        LaunchedEffect(error) {
            snackbarHostState.showSnackbar(error)
            viewModel.clearError()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            ZeniTopBar(
                title = stringResource(R.string.dashboard_title),
                actions = {
                    TextButton(
                        onClick = { showOpeningBalanceDialog = true },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.opening_balance))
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
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = innerPadding,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "month") {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        IconButton(onClick = viewModel::selectPreviousMonth) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.previous_month),
                            )
                        }
                        Text(
                            text = state.selectedMonth.format(
                                DateTimeFormatter.ofPattern("MMMM yyyy"),
                            ),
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
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = stringResource(R.string.available_balance),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = balance,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 6.dp),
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    ) {
                        SummaryCard(
                            title = stringResource(R.string.monthly_income),
                            value = Formatters.formatCurrency(state.monthlyIncomePaise),
                            valueColor = MaterialTheme.colorScheme.income,
                            modifier = Modifier.weight(1f),
                        )
                        SummaryCard(
                            title = stringResource(R.string.monthly_expenses),
                            value = Formatters.formatCurrency(state.monthlyExpensePaise),
                            valueColor = MaterialTheme.colorScheme.expense,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item(key = "savings") {
                    SummaryCard(
                        title = stringResource(R.string.net_savings),
                        value = Formatters.formatCurrency(state.netSavingsPaise),
                        valueColor = if (state.netSavingsPaise >= 0L) {
                            MaterialTheme.colorScheme.income
                        } else {
                            MaterialTheme.colorScheme.expense
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                item(key = "quick_actions") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Button(
                            onClick = onAddExpense,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.add_expense))
                        }
                        Button(
                            onClick = onAddIncome,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.add_income))
                        }
                    }
                }

                item(key = "spending_header") {
                    Text(
                        text = stringResource(R.string.spending_by_category),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }

                if (state.categorySpending.isEmpty()) {
                    item(key = "spending_empty") {
                        EmptyState(
                            title = stringResource(R.string.no_spending_title),
                            message = stringResource(R.string.no_expenses_this_month),
                        )
                    }
                } else {
                    items(
                        items = state.categorySpending,
                        key = { it.categoryId },
                    ) { spending ->
                        ListItem(
                            leadingContent = {
                                CategoryIcon(icon = spending.icon, type = TransactionType.EXPENSE)
                            },
                            headlineContent = { Text(spending.name) },
                            supportingContent = {
                                Text(
                                    text = stringResource(
                                        R.string.percentage_of_expenses,
                                        Formatters.formatPercentage(spending.percentageBasisPoints),
                                    ),
                                )
                            },
                            trailingContent = {
                                Text(
                                    text = Formatters.formatCurrency(spending.amountPaise),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            },
                        )
                    }
                }

                item(key = "recent_header") {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.recent_transactions),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        TextButton(
                            onClick = onViewAllTransactions,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.view_all))
                        }
                    }
                }

                if (state.recentTransactions.isEmpty()) {
                    item(key = "recent_empty") {
                        EmptyState(
                            title = stringResource(R.string.no_transactions_title),
                            message = stringResource(R.string.no_transactions_message),
                            action = {
                                Button(
                                    onClick = onAddExpense,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(stringResource(R.string.add_transaction))
                                }
                            },
                        )
                    }
                } else {
                    items(
                        items = state.recentTransactions,
                        key = { it.id },
                    ) { transaction ->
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
