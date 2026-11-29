package com.zeni.app.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zeni.app.core.util.Formatters
import com.zeni.app.presentation.theme.DeepForest
import com.zeni.app.presentation.theme.Lavender
import com.zeni.app.presentation.theme.LimeGreen
import com.zeni.app.presentation.theme.expense
import java.math.BigInteger
import kotlin.math.abs
import kotlin.math.min

/** Zeni's brand palette shared by charts, tuned to stay legible in both themes. */
@Composable
fun reportChartColors(): List<Color> {
    val isDark = MaterialTheme.colorScheme.background.luminance() <= 0.5f
    return if (isDark) {
        listOf(
            LimeGreen,
            Lavender,
            Color(0xFF8FB79A),
            Color(0xFFEBA994),
            Color(0xFFD8CFBC),
            Color(0xFFB6A2E8),
        )
    } else {
        listOf(
            DeepForest,
            Lavender,
            LimeGreen,
            Color(0xFFC7A15A),
            Color(0xFFA34A3B),
            Color(0xFF8FA79A),
        )
    }
}

data class ReportBarEntry(
    val label: String,
    val value: Long,
    val color: Color,
)

data class ReportLineSeries(
    val label: String,
    val color: Color,
    val values: List<Long>,
)

data class ReportDonutEntry(
    val label: String,
    val value: Long,
    val color: Color,
)

/** Lightweight bar chart. Ratios are computed with integers; Float is used only for drawing. */
@Composable
fun ReportBarChart(
    entries: List<ReportBarEntry>,
    emptyLabel: String,
    modifier: Modifier = Modifier,
    barHeight: Dp = 128.dp,
    chartDescription: String? = null,
) {
    val semanticsModifier = if (chartDescription != null) {
        Modifier.semantics(mergeDescendants = true) { contentDescription = chartDescription }
    } else {
        Modifier
    }
    if (entries.isEmpty()) {
        Text(
            text = emptyLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = semanticsModifier,
        )
        return
    }

    val maximum = entries.maxOf { if (it.value == Long.MIN_VALUE) Long.MAX_VALUE else abs(it.value) }
    Column(modifier = modifier.then(semanticsModifier)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = Formatters.formatCurrency(0L),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = Formatters.formatCurrency(maximum),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .padding(top = 10.dp),
        ) {
            entries.forEach { entry ->
                val fraction = ChartMath.ratioBasis(entry.value, maximum) / 10_000f
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(fraction)
                        .background(
                            color = entry.color,
                            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                        ),
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        ) {
            entries.forEach { entry ->
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Simple multi-series line chart with a zero baseline for negative net-savings months. */
@Composable
fun ReportLineChart(
    series: List<ReportLineSeries>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    chartDescription: String? = null,
) {
    val magnitude = series
        .flatMap { it.values }
        .maxOfOrNull { if (it == Long.MIN_VALUE) Long.MAX_VALUE else abs(it) }
        ?.coerceAtLeast(1L)
        ?: 1L
    val baselineColor = MaterialTheme.colorScheme.outlineVariant
    val semanticsModifier = if (chartDescription != null) {
        Modifier.semantics(mergeDescendants = true) { contentDescription = chartDescription }
    } else {
        Modifier
    }

    Column(modifier = modifier.then(semanticsModifier)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            series.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(item.color, RoundedCornerShape(2.dp)),
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .padding(top = 8.dp),
        ) {
            val zeroY = size.height / 2f
            drawLine(
                color = baselineColor,
                start = Offset(0f, zeroY),
                end = Offset(size.width, zeroY),
                strokeWidth = 1.dp.toPx(),
            )

            series.forEach { item ->
                val points = item.values.mapIndexed { index, value ->
                    val basis = ChartMath.signedRatioBasis(value, magnitude)
                    val x = if (item.values.size == 1) {
                        size.width / 2f
                    } else {
                        index * size.width / (item.values.size - 1).toFloat()
                    }
                    val y = zeroY - (basis / 10_000f) * (zeroY * 0.9f)
                    Offset(x, y)
                }
                val path = Path().apply {
                    points.firstOrNull()?.let { moveTo(it.x, it.y) }
                    points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path = path,
                    color = item.color,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
                points.forEach { point ->
                    drawCircle(color = item.color, radius = 4.dp.toPx(), center = point)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            labels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Donut chart for category distribution; the full values stay in the accompanying legend. */
@Composable
fun ReportDonutChart(
    entries: List<ReportDonutEntry>,
    modifier: Modifier = Modifier,
    centerLabel: String? = null,
    chartDescription: String? = null,
) {
    val total = entries.fold(0L) { sum, entry -> sum + entry.value.coerceAtLeast(0L) }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val semanticsModifier = if (chartDescription != null) {
        Modifier.semantics(mergeDescendants = true) { contentDescription = chartDescription }
    } else {
        Modifier
    }
    Box(
        modifier = modifier.size(160.dp).then(semanticsModifier),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 22.dp.toPx()
            val diameter = min(size.width, size.height) - strokeWidth
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth),
            )
            var startAngle = -90f
            entries.forEach { entry ->
                val sweep = 360f * ChartMath.ratioBasis(entry.value, total) / 10_000f
                if (sweep > 0f) {
                    drawArc(
                        color = entry.color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth),
                    )
                    startAngle += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (centerLabel != null) {
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = Formatters.formatCompactCurrency(total),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** Integer-only chart ratios. All monetary inputs remain Long paise. */
private object ChartMath {

    fun ratioBasis(value: Long, total: Long): Int {
        if (total <= 0L) return 0
        val bounded = value.coerceAtLeast(0L)
        val basis = BigInteger.valueOf(bounded)
            .multiply(BigInteger.valueOf(10_000L))
            .divide(BigInteger.valueOf(total))
        return if (basis > BigInteger.valueOf(10_000L)) 10_000 else basis.toInt()
    }

    fun signedRatioBasis(value: Long, magnitude: Long): Int {
        if (magnitude <= 0L) return 0
        val basis = BigInteger.valueOf(value)
            .multiply(BigInteger.valueOf(10_000L))
            .divide(BigInteger.valueOf(magnitude))
        return when {
            basis > BigInteger.valueOf(10_000L) -> 10_000
            basis < BigInteger.valueOf(-10_000L) -> -10_000
            else -> basis.toInt()
        }
    }
}
