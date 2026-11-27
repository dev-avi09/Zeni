package com.zeni.app.presentation.screens.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zeni.app.R
import com.zeni.app.core.util.Formatters
import com.zeni.app.domain.usecase.CalculateBudgetUsage.BudgetStatus
import com.zeni.app.domain.usecase.FinancialReports.CategoryAmount
import com.zeni.app.domain.usecase.FinancialReports.CategoryTrend
import com.zeni.app.presentation.components.BudgetProgressBar
import com.zeni.app.presentation.components.EmptyState
import com.zeni.app.presentation.components.ReportBarChart
import com.zeni.app.presentation.components.ReportBarEntry
import com.zeni.app.presentation.components.ReportDonutChart
import com.zeni.app.presentation.components.ReportDonutEntry
import com.zeni.app.presentation.components.ReportLineChart
import com.zeni.app.presentation.components.ReportLineSeries
import com.zeni.app.presentation.components.SummaryCard
import com.zeni.app.presentation.components.ZeniTopBar
import com.zeni.app.presentation.components.reportChartColors
import com.zeni.app.presentation.theme.expense
import com.zeni.app.presentation.theme.income
import com.zeni.app.presentation.theme.warning
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.abs

private val weekLabelFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")
private val dayLabelFormatter = DateTimeFormatter.ofPattern("EEE")
private val monthLabelFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")
private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: ReportsViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var sourceExpanded by remember { mutableStateOf(false) }

    state.error?.let { error ->
        LaunchedEffect(error) {
            snackbarHostState.showSnackbar(error)
            viewModel.clearError()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            ZeniTopBar(title = stringResource(R.string.reports_title))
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
                item(key = "tabs") {
                    ReportTabs(
                        selectedTab = state.selectedTab,
                        onSelectTab = viewModel::selectTab,
                    )
                }
                item(key = "source_filter") {
                    val selectedSource = state.incomeCategories
                        .firstOrNull { it.id == state.selectedIncomeCategoryId }
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = sourceExpanded,
                            onExpandedChange = { sourceExpanded = it },
                        ) {
                            OutlinedTextField(
                                value = selectedSource?.name.orEmpty(),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.report_source_filter)) },
                                placeholder = { Text(stringResource(R.string.filter_all_sources)) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = sourceExpanded)
                                },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth(),
                            )
                            ExposedDropdownMenu(
                                expanded = sourceExpanded,
                                onDismissRequest = { sourceExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.filter_all_sources)) },
                                    onClick = {
                                        viewModel.selectIncomeCategory(null)
                                        sourceExpanded = false
                                    },
                                )
                                state.incomeCategories.forEach { category ->
                                    DropdownMenuItem(
                                        text = { Text(category.name) },
                                        onClick = {
                                            viewModel.selectIncomeCategory(category.id)
                                            sourceExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                        if (state.selectedIncomeCategoryId != null) {
                            Text(
                                text = stringResource(R.string.source_filter_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                item(key = "opening_note") {
                    Text(
                        text = stringResource(R.string.opening_balance_excluded),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                when (state.selectedTab) {
                    ReportTab.WEEKLY -> weeklyContent(state, viewModel)
                    ReportTab.MONTHLY -> monthlyContent(state, viewModel)
                    ReportTab.TRENDS -> trendsContent(state, viewModel)
                }
            }
        }
    }
}

@Composable
private fun ReportTabs(
    selectedTab: ReportTab,
    onSelectTab: (ReportTab) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        FilterChip(
            selected = selectedTab == ReportTab.WEEKLY,
            onClick = { onSelectTab(ReportTab.WEEKLY) },
            label = { Text(stringResource(R.string.report_tab_weekly)) },
            modifier = Modifier
                .height(48.dp)
                .semantics { role = Role.Tab },
        )
        FilterChip(
            selected = selectedTab == ReportTab.MONTHLY,
            onClick = { onSelectTab(ReportTab.MONTHLY) },
            label = { Text(stringResource(R.string.report_tab_monthly)) },
            modifier = Modifier
                .height(48.dp)
                .semantics { role = Role.Tab },
        )
        FilterChip(
            selected = selectedTab == ReportTab.TRENDS,
            onClick = { onSelectTab(ReportTab.TRENDS) },
            label = { Text(stringResource(R.string.report_tab_trends)) },
            modifier = Modifier
                .height(48.dp)
                .semantics { role = Role.Tab },
        )
    }
}

@Composable
private fun PeriodNavigation(
    label: String,
    previousContentDescription: String,
    nextContentDescription: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    canNavigateNext: Boolean,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        IconButton(onClick = onPrevious) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = previousContentDescription,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
        )
        IconButton(onClick = onNext, enabled = canNavigateNext) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = nextContentDescription,
            )
        }
    }
}

private fun LazyListScope.weeklyContent(
    state: ReportsUiState,
    viewModel: ReportsViewModel,
) {
    val report = state.weeklyReport ?: return

    item(key = "week_nav") {
        PeriodNavigation(
            label = stringResource(
                R.string.week_of,
                report.weekStart.format(weekLabelFormatter),
            ),
            previousContentDescription = stringResource(R.string.previous_week),
            nextContentDescription = stringResource(R.string.next_week),
            onPrevious = viewModel::selectPreviousWeek,
            onNext = viewModel::selectNextWeek,
            canNavigateNext = state.canNavigateNextWeek,
        )
    }

    item(key = "week_summary") {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            SummaryCard(
                title = stringResource(R.string.weekly_income),
                value = Formatters.formatCurrency(report.incomePaise),
                valueColor = MaterialTheme.colorScheme.income,
                modifier = Modifier.weight(1f),
            )
            SummaryCard(
                title = stringResource(R.string.weekly_expenses),
                value = Formatters.formatCurrency(report.expensePaise),
                valueColor = MaterialTheme.colorScheme.expense,
                modifier = Modifier.weight(1f),
            )
        }
    }

    item(key = "week_savings") {
        SummaryCard(
            title = stringResource(R.string.net_savings),
            value = Formatters.formatCurrency(report.netSavingsPaise),
            valueColor = savingsColor(report.netSavingsPaise),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }

    item(key = "week_daily") {
        val colors = reportChartColors()
        val emptyLabel = stringResource(R.string.chart_no_data)
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.daily_expenses),
                    style = MaterialTheme.typography.titleMedium,
                )
                val dayEntries = report.dailyExpenses.map { day ->
                    ReportBarEntry(
                        label = day.date.format(dayLabelFormatter),
                        value = day.expensePaise,
                        color = colors[0],
                    )
                }
                ReportBarChart(
                    entries = dayEntries,
                    emptyLabel = emptyLabel,
                    chartDescription = barChartDescription(
                        stringResource(R.string.daily_expenses),
                        dayEntries,
                    ),
                    modifier = Modifier.padding(top = 12.dp),
                )
                val highest = report.highestSpendingDay?.let { day ->
                    report.dailyExpenses.firstOrNull { it.date == day }
                }
                Text(
                    text = if (highest == null) {
                        stringResource(R.string.no_spending_this_week)
                    } else {
                        stringResource(
                            R.string.highest_spending_day,
                        ) + " ${highest.date.format(weekLabelFormatter)} · ${
                            Formatters.formatCurrency(highest.expensePaise)
                        }"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }

    item(key = "week_categories") {
        val colors = reportChartColors()
        val emptyLabel = stringResource(R.string.chart_no_data)
        CategoryDistributionCard(
            title = stringResource(R.string.report_category_distribution),
            categories = report.categories,
            colors = colors,
            emptyLabel = emptyLabel,
        )
    }
}

private fun LazyListScope.monthlyContent(
    state: ReportsUiState,
    viewModel: ReportsViewModel,
) {
    val report = state.monthlyReport ?: return

    item(key = "month_nav") {
        PeriodNavigation(
            label = report.month.format(monthLabelFormatter),
            previousContentDescription = stringResource(R.string.previous_month),
            nextContentDescription = stringResource(R.string.next_month),
            onPrevious = viewModel::selectPreviousMonth,
            onNext = viewModel::selectNextMonth,
            canNavigateNext = state.canNavigateNextMonth,
        )
    }

    item(key = "month_summary") {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            SummaryCard(
                title = stringResource(R.string.monthly_income),
                value = Formatters.formatCurrency(report.incomePaise),
                valueColor = MaterialTheme.colorScheme.income,
                modifier = Modifier.weight(1f),
            )
            SummaryCard(
                title = stringResource(R.string.monthly_expenses),
                value = Formatters.formatCurrency(report.expensePaise),
                valueColor = MaterialTheme.colorScheme.expense,
                modifier = Modifier.weight(1f),
            )
        }
    }

    item(key = "month_savings") {
        SummaryCard(
            title = stringResource(R.string.net_savings),
            value = Formatters.formatCurrency(report.netSavingsPaise),
            valueColor = savingsColor(report.netSavingsPaise),
            supportingText = if (report.savingsRateBasisPoints == null) {
                stringResource(R.string.savings_rate_unavailable)
            } else {
                stringResource(
                    R.string.savings_rate_value,
                    formatUtilization(report.savingsRateBasisPoints),
                )
            },
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }

    item(key = "month_highest_category") {
        SummaryCard(
            title = stringResource(R.string.highest_spending_category),
            value = report.highestSpendingCategory?.name
                ?: stringResource(R.string.no_report_data),
            supportingText = report.highestSpendingCategory?.let { category ->
                stringResource(
                    R.string.report_percentage,
                    formatUtilization(category.percentageBasisPoints),
                ) + " · ${Formatters.formatCurrency(category.amountPaise)}"
            },
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }

    item(key = "month_categories") {
        val colors = reportChartColors()
        val emptyLabel = stringResource(R.string.chart_no_data)
        CategoryDistributionCard(
            title = stringResource(R.string.spending_by_category),
            categories = report.categories,
            colors = colors,
            emptyLabel = emptyLabel,
        )
    }

    item(key = "month_budgets") {
        BudgetComparisonCard(report = report)
    }

    item(key = "month_comparison") {
        PreviousMonthCard(report = report)
    }
}

private fun LazyListScope.trendsContent(
    state: ReportsUiState,
    viewModel: ReportsViewModel,
) {
    val report = state.historicalReport ?: return

    item(key = "trend_nav") {
        PeriodNavigation(
            label = stringResource(R.string.trend_period, state.selectedMonth.format(monthLabelFormatter)),
            previousContentDescription = stringResource(R.string.previous_month),
            nextContentDescription = stringResource(R.string.next_month),
            onPrevious = viewModel::selectPreviousMonth,
            onNext = viewModel::selectNextMonth,
            canNavigateNext = state.canNavigateNextMonth,
        )
    }

    item(key = "trend_summary") {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            SummaryCard(
                title = stringResource(R.string.monthly_income),
                value = Formatters.formatCurrency(report.totalIncomePaise),
                valueColor = MaterialTheme.colorScheme.income,
                modifier = Modifier.weight(1f),
            )
            SummaryCard(
                title = stringResource(R.string.monthly_expenses),
                value = Formatters.formatCurrency(report.totalExpensePaise),
                valueColor = MaterialTheme.colorScheme.expense,
                modifier = Modifier.weight(1f),
            )
        }
    }

    item(key = "trend_lines") {
        val colors = reportChartColors()
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.historical_trends),
                    style = MaterialTheme.typography.titleMedium,
                )
                val trendSeries = listOf(
                    ReportLineSeries(
                        label = stringResource(R.string.trend_income),
                        color = colors[0],
                        values = report.months.map { it.incomePaise },
                    ),
                    ReportLineSeries(
                        label = stringResource(R.string.trend_expenses),
                        color = colors[1],
                        values = report.months.map { it.expensePaise },
                    ),
                    ReportLineSeries(
                        label = stringResource(R.string.trend_net_savings),
                        color = colors[2],
                        values = report.months.map { it.netSavingsPaise },
                    ),
                )
                val trendLabels = report.months.map { it.month.format(shortMonthFormatter) }
                ReportLineChart(
                    series = trendSeries,
                    labels = trendLabels,
                    chartDescription = lineChartDescription(trendSeries, trendLabels),
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }

    item(key = "trend_empty") {
        if (report.totalIncomePaise == 0L && report.totalExpensePaise == 0L) {
            Text(
                text = stringResource(R.string.no_report_data),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }

    item(key = "trend_categories") {
        val colors = reportChartColors()
        val emptyLabel = stringResource(R.string.chart_no_data)
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.category_comparison),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (report.categories.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_report_data),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else {
                    val categoryEntries = report.categories.mapIndexed { index, category ->
                        ReportBarEntry(
                            label = category.name.take(6),
                            value = category.totalPaise,
                            color = colors[index % colors.size],
                        )
                    }
                    ReportBarChart(
                        entries = categoryEntries,
                        emptyLabel = emptyLabel,
                        chartDescription = barChartDescription(
                            stringResource(R.string.category_comparison),
                            categoryEntries,
                        ),
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    report.categories.forEachIndexed { index, category ->
                        CategoryLegendRow(
                            name = category.name,
                            amountPaise = category.totalPaise,
                            percentageBasisPoints = category.percentageBasisPoints,
                            color = colors[index % colors.size],
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDistributionCard(
    title: String,
    categories: List<CategoryAmount>,
    colors: List<Color>,
    emptyLabel: String,
) {
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (categories.isEmpty()) {
                Text(
                    text = emptyLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                ) {
                    val donutEntries = categories.mapIndexed { index, category ->
                        ReportDonutEntry(
                            label = category.name,
                            value = category.amountPaise,
                            color = colors[index % colors.size],
                        )
                    }
                    ReportDonutChart(
                        entries = donutEntries,
                        centerLabel = stringResource(R.string.report_total),
                        chartDescription = donutChartDescription(
                            title,
                            donutEntries,
                            donutEntries.fold(0L) { sum, entry -> sum + entry.value.coerceAtLeast(0L) },
                        ),
                    )
                    Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                        categories.forEachIndexed { index, category ->
                            CategoryLegendRow(
                                name = category.name,
                                amountPaise = category.amountPaise,
                                percentageBasisPoints = category.percentageBasisPoints,
                                color = colors[index % colors.size],
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryLegendRow(
    name: String,
    amountPaise: Long,
    percentageBasisPoints: Int,
    color: Color,
) {
    ListItem(
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(color, MaterialTheme.shapes.small),
            )
        },
        headlineContent = {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(
                text = stringResource(
                    R.string.report_percentage,
                    formatUtilization(percentageBasisPoints),
                ),
            )
        },
        trailingContent = {
            Text(
                text = Formatters.formatCurrency(amountPaise),
                style = MaterialTheme.typography.titleSmall,
            )
        },
    )
}

@Composable
private fun BudgetComparisonCard(
    report: com.zeni.app.domain.usecase.FinancialReports.MonthlyReport,
) {
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.budget_vs_actual),
                style = MaterialTheme.typography.titleMedium,
            )
            if (report.budgetComparisons.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_budgets_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.budgeted_spending_total),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = Formatters.formatCurrency(report.budgetedTotalPaise),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.actual_spending),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = Formatters.formatCurrency(report.budgetedActualPaise),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.expense,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                report.budgetComparisons.forEach { comparison ->
                    Column(modifier = Modifier.padding(top = 16.dp)) {
                        Text(
                            text = comparison.categoryName,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stringResource(
                                R.string.budget_spent_of,
                                Formatters.formatCurrency(comparison.actualPaise),
                                Formatters.formatCurrency(comparison.budgetPaise),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        BudgetProgressBar(
                            utilizationBasisPoints = comparison.utilizationBasisPoints,
                            status = comparison.status,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        Text(
                            text = if (comparison.remainingPaise >= 0L) {
                                stringResource(
                                    R.string.budget_remaining,
                                    Formatters.formatCurrency(comparison.remainingPaise),
                                )
                            } else {
                                stringResource(
                                    R.string.budget_over_by,
                                    Formatters.formatCurrency(abs(comparison.remainingPaise)),
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor(comparison.status),
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        Text(
                            text = stringResource(
                                R.string.budget_utilization,
                                formatUtilization(comparison.utilizationBasisPoints),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor(comparison.status),
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviousMonthCard(
    report: com.zeni.app.domain.usecase.FinancialReports.MonthlyReport,
) {
    val comparison = report.previousMonth
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.previous_month_comparison),
                style = MaterialTheme.typography.titleMedium,
            )
            if (comparison.expenseChangeBasisPoints == null &&
                comparison.incomeDeltaPaise == 0L &&
                comparison.expenseDeltaPaise == 0L
            ) {
                Text(
                    text = stringResource(R.string.no_previous_month_data),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                Text(
                    text = stringResource(R.string.comparison_income, deltaText(comparison.incomeDeltaPaise)),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    text = stringResource(
                        R.string.comparison_expenses,
                        deltaText(comparison.expenseDeltaPaise),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Text(
                    text = stringResource(
                        R.string.comparison_net_savings,
                        deltaText(comparison.netSavingsDeltaPaise),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
                comparison.expenseChangeBasisPoints?.let { basisPoints ->
                    Text(
                        text = stringResource(
                            R.string.comparison_expense_change,
                            formatUtilization(basisPoints),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun deltaText(paise: Long): String {
    val magnitude = if (paise == Long.MIN_VALUE) Long.MAX_VALUE else abs(paise)
    val formatted = Formatters.formatCurrency(magnitude)
    return if (paise >= 0L) "+$formatted" else "-$formatted"
}

@Composable
private fun formatUtilization(basisPoints: Int): String =
    if (basisPoints == Int.MAX_VALUE) {
        stringResource(R.string.budget_not_applicable)
    } else {
        Formatters.formatPercentage(basisPoints)
    }

@Composable
private fun savingsColor(paise: Long): Color = if (paise >= 0L) {
    MaterialTheme.colorScheme.income
} else {
    MaterialTheme.colorScheme.expense
}

@Composable
private fun statusColor(status: BudgetStatus): Color = when (status) {
    BudgetStatus.NORMAL -> MaterialTheme.colorScheme.primary
    BudgetStatus.WARNING -> MaterialTheme.colorScheme.warning
    BudgetStatus.EXCEEDED -> MaterialTheme.colorScheme.error
}

/** Text alternative for charts, so TalkBack users get the values instead of just shapes. */
@Composable
private fun barChartDescription(title: String, entries: List<ReportBarEntry>): String =
    stringResource(
        R.string.chart_summary,
        "$title. " + entries.joinToString("; ") {
            "${it.label}: ${Formatters.formatCurrency(it.value)}"
        },
    )

@Composable
private fun lineChartDescription(series: List<ReportLineSeries>, labels: List<String>): String =
    stringResource(
        R.string.chart_summary,
        series.joinToString("; ") { item ->
            item.label + ": " + item.values.mapIndexed { index, value ->
                "${labels.getOrNull(index).orEmpty()} ${Formatters.formatCurrency(value)}"
            }.joinToString(", ")
        },
    )

@Composable
private fun donutChartDescription(
    title: String,
    entries: List<ReportDonutEntry>,
    totalPaise: Long,
): String = stringResource(
    R.string.chart_summary,
    "$title. Total ${Formatters.formatCurrency(totalPaise)}. " + entries.joinToString("; ") {
        "${it.label}: ${Formatters.formatCurrency(it.value)}"
    },
)
