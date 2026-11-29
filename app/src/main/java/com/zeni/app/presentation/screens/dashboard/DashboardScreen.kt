package com.zeni.app.presentation.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zeni.app.R
import com.zeni.app.core.util.Formatters
import com.zeni.app.domain.usecase.FinancialCalculations.CategorySpending
import com.zeni.app.domain.usecase.SafeToSpend
import com.zeni.app.domain.usecase.SafeToSpendStatus
import com.zeni.app.presentation.components.EmptyState
import com.zeni.app.presentation.components.ProfileAvatar
import com.zeni.app.presentation.components.ReportDonutChart
import com.zeni.app.presentation.components.ReportDonutEntry
import com.zeni.app.presentation.components.TransactionItem
import com.zeni.app.presentation.components.reportChartColors
import com.zeni.app.presentation.theme.DeepForest
import com.zeni.app.presentation.theme.Lavender
import com.zeni.app.presentation.theme.LimeGreen
import com.zeni.app.presentation.theme.OnForest
import com.zeni.app.presentation.theme.expense
import java.time.format.DateTimeFormatter

/** The Home greeting uses only the first word of the locally stored name. */
internal fun firstNameOf(displayName: String?): String? =
    displayName?.trim()?.split(Regex("\\s+"))?.firstOrNull()?.takeIf { it.isNotEmpty() }

private val HomePanelShape = RoundedCornerShape(20.dp)
private val HomeTileShape = RoundedCornerShape(18.dp)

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
    onOpenBudgets: () -> Unit,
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
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showQuickAdd = true },
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                containerColor = LimeGreen,
                contentColor = DeepForest,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.quick_add),
                    modifier = Modifier.size(26.dp),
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
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                item(key = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.home_wordmark),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = greeting,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                            Text(
                                text = stringResource(R.string.home_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        Box {
                            ProfileAvatar(
                                imageBitmap = state.avatarBitmap,
                                displayName = state.displayName,
                                avatarPreset = state.avatarPreset,
                                size = 52.dp,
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
                    MonthStrip(
                        label = state.selectedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                        canNavigateNext = state.canNavigateNext,
                        onPrevious = viewModel::selectPreviousMonth,
                        onNext = viewModel::selectNextMonth,
                    )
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
                    BalanceHero(
                        balance = balance,
                        netSavings = Formatters.formatCurrency(state.netSavingsPaise),
                        netIsPositive = state.netSavingsPaise >= 0L,
                        monthOpeningBalance = Formatters.formatCurrency(state.monthlyOpeningBalancePaise),
                        monthClosingBalance = Formatters.formatCurrency(state.monthlyClosingBalancePaise),
                        detail = detail,
                        allTimeNote = allTimeNote,
                        onOpeningBalance = { showOpeningBalanceDialog = true },
                        description = balanceDescription,
                    )
                }

                item(key = "safe_to_spend") {
                    SafeToSpendCard(
                        safeToSpend = state.safeToSpend,
                        onConfigure = onOpenBudgets,
                    )
                }

                item(key = "monthly") {
                    MonthlySummary(
                        income = Formatters.formatCompactCurrency(state.monthlyIncomePaise),
                        expenses = Formatters.formatCompactCurrency(state.monthlyExpensePaise),
                        net = Formatters.formatCompactCurrency(state.netSavingsPaise),
                    )
                }

                item(key = "spending") {
                    SpendingOverview(spending = state.categorySpending)
                }

                item(key = "recent") {
                    RecentTransactions(
                        transactions = state.recentTransactions,
                        categories = state.categories,
                        onViewAll = onViewAllTransactions,
                        onEdit = onEditTransaction,
                        onQuickAdd = { showQuickAdd = true },
                    )
                }
            }
        }
    }

    if (showQuickAdd) {
        ModalBottomSheet(
            onDismissRequest = { showQuickAdd = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.quick_add),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.quick_add_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                QuickAddChoice(
                    label = stringResource(R.string.add_expense),
                    containerColor = Lavender,
                    onClick = {
                        showQuickAdd = false
                        onAddExpense()
                    },
                )
                QuickAddChoice(
                    label = stringResource(R.string.add_income),
                    containerColor = LimeGreen,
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
private fun MonthStrip(
    label: String,
    canNavigateNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .border(
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                RoundedCornerShape(50),
            )
            .background(MaterialTheme.colorScheme.surface)
            .heightIn(min = 52.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.previous_month),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        IconButton(onClick = onNext, enabled = canNavigateNext) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(R.string.next_month),
            )
        }
    }
}

@Composable
private fun BalanceHero(
    balance: String,
    netSavings: String,
    netIsPositive: Boolean,
    monthOpeningBalance: String,
    monthClosingBalance: String,
    detail: String,
    allTimeNote: String,
    onOpeningBalance: () -> Unit,
    description: String,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HomePanelShape)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), HomePanelShape)
            .background(MaterialTheme.colorScheme.surface)
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.available_balance).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = onOpeningBalance,
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Text(stringResource(R.string.opening_balance_action))
                }
            }
            Text(
                text = balance,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 6.dp),
            )
            Row(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (netIsPositive) LimeGreen else Lavender)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.net_savings),
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepForest,
                )
                Text(
                    text = if (netIsPositive) "+$netSavings" else netSavings,
                    style = MaterialTheme.typography.titleSmall,
                    color = DeepForest,
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(top = 14.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.month_opening_balance),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = monthOpeningBalance,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.month_closing_balance),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = monthClosingBalance,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 14.dp),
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

@Composable
private fun SafeToSpendCard(
    safeToSpend: SafeToSpend,
    onConfigure: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HomePanelShape)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), HomePanelShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(18.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.safe_to_spend).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SafeToSpendStatusPill(status = safeToSpend.status)
            }

            if (!safeToSpend.hasEssentialBudgets) {
                Text(
                    text = stringResource(R.string.safe_to_spend_no_budgets),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Text(
                    text = stringResource(R.string.safe_to_spend_configure_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                TextButton(
                    onClick = onConfigure,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .heightIn(min = 44.dp),
                ) {
                    Text(stringResource(R.string.configure_budgets))
                }
            } else {
                Text(
                    text = Formatters.formatCurrency(safeToSpend.safeToSpendPaise),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    text = stringResource(R.string.safe_to_spend_caption),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.safe_to_spend_reserved),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val categories = safeToSpend.categoryNames.take(3).joinToString(" · ")
                        if (categories.isNotEmpty()) {
                            val suffix = if (safeToSpend.categoryNames.size > 3) {
                                " +${safeToSpend.categoryNames.size - 3}"
                            } else {
                                ""
                            }
                            Text(
                                text = categories + suffix,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = Formatters.formatCurrency(safeToSpend.reservedPaise),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (safeToSpend.shortfallPaise > 0L) {
                    Text(
                        text = stringResource(
                            R.string.safe_to_spend_shortfall,
                            Formatters.formatCurrency(safeToSpend.shortfallPaise),
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.expense,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SafeToSpendStatusPill(status: SafeToSpendStatus) {
    val label = when (status) {
        SafeToSpendStatus.ON_TRACK -> stringResource(R.string.budget_normal)
        SafeToSpendStatus.WARNING -> stringResource(R.string.safe_to_spend_status_warning)
        SafeToSpendStatus.NOT_CONFIGURED -> stringResource(R.string.safe_to_spend_status_setup)
    }
    val containerColor = when (status) {
        SafeToSpendStatus.ON_TRACK -> LimeGreen
        SafeToSpendStatus.WARNING -> Lavender
        SafeToSpendStatus.NOT_CONFIGURED -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when (status) {
        SafeToSpendStatus.NOT_CONFIGURED -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> DeepForest
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
        )
    }
}

@Composable
private fun MonthlySummary(income: String, expenses: String, net: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SummaryTile(
            label = stringResource(R.string.monthly_income),
            amount = income,
            containerColor = LimeGreen,
            contentColor = DeepForest,
            modifier = Modifier.weight(1f),
        )
        SummaryTile(
            label = stringResource(R.string.monthly_expenses),
            amount = expenses,
            containerColor = Lavender,
            contentColor = DeepForest,
            modifier = Modifier.weight(1f),
        )
        SummaryTile(
            label = stringResource(R.string.net_savings),
            amount = net,
            containerColor = DeepForest,
            contentColor = OnForest,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SummaryTile(
    label: String,
    amount: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(HomeTileShape)
            .background(containerColor)
            .heightIn(min = 104.dp)
            .padding(14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                color = contentColor,
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleLarge,
                color = contentColor,
            )
        }
    }
}

@Composable
private fun SpendingOverview(spending: List<CategorySpending>) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HomePanelShape)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), HomePanelShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(20.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.spending_overview),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.home_spending_caption),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
            if (spending.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_expenses_this_month),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 14.dp),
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
                        .padding(top = 16.dp),
                )
                spending.take(5).forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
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
                            color = MaterialTheme.colorScheme.onSurface,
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
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentTransactions(
    transactions: List<com.zeni.app.domain.model.Transaction>,
    categories: List<com.zeni.app.domain.model.Category>,
    onViewAll: () -> Unit,
    onEdit: (Long) -> Unit,
    onQuickAdd: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HomePanelShape)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), HomePanelShape)
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.recent_transactions),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.home_recent_caption),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                TextButton(
                    onClick = onViewAll,
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Text(stringResource(R.string.view_all))
                }
            }
            if (transactions.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.no_transactions_title),
                    message = stringResource(R.string.no_transactions_message),
                    action = {
                        TextButton(
                            onClick = onQuickAdd,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.quick_add))
                        }
                    },
                )
            } else {
                transactions.forEach { transaction ->
                    TransactionItem(
                        transaction = transaction,
                        category = categories.firstOrNull { it.id == transaction.categoryId },
                        onClick = { onEdit(transaction.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAddChoice(
    label: String,
    containerColor: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HomeTileShape)
            .background(containerColor)
            .heightIn(min = 64.dp)
            .padding(horizontal = 18.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = DeepForest,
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
        title = {
            Text(
                text = stringResource(R.string.opening_balance),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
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
