package com.zeni.app.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.zeni.app.domain.usecase.CalculateBudgetUsage
import com.zeni.app.presentation.theme.warning

/**
 * Reusable budget utilisation bar. The clamped integer basis-point value is converted to a
 * UI progress fraction only at the drawing boundary; no monetary arithmetic uses Float.
 */
@Composable
fun BudgetProgressBar(
    utilizationBasisPoints: Int,
    status: CalculateBudgetUsage.BudgetStatus,
    modifier: Modifier = Modifier,
) {
    val clamped = utilizationBasisPoints
        .coerceAtLeast(0)
        .coerceAtMost(CalculateBudgetUsage.EXCEEDED_THRESHOLD_BASIS_POINTS)
    val progress = clamped.toFloat() /
        CalculateBudgetUsage.EXCEEDED_THRESHOLD_BASIS_POINTS.toFloat()
    val indicatorColor = when (status) {
        CalculateBudgetUsage.BudgetStatus.NORMAL -> MaterialTheme.colorScheme.primary
        CalculateBudgetUsage.BudgetStatus.WARNING -> MaterialTheme.colorScheme.warning
        CalculateBudgetUsage.BudgetStatus.EXCEEDED -> MaterialTheme.colorScheme.error
    }

    Column(modifier = modifier) {
        LinearProgressIndicator(
            progress = { progress },
            color = indicatorColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
