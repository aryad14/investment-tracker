package dev.arya.investmenttracker.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.rememberDefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.fill
import com.patrykandpatrick.vico.compose.common.shader.verticalGradient
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.patrykandpatrick.vico.core.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.core.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.core.common.shader.ShaderProvider
import dev.arya.investmenttracker.core.common.CurrencyFormatter
import dev.arya.investmenttracker.core.common.DateUtils
import dev.arya.investmenttracker.core.designsystem.LocalSemanticFinanceColors
import dev.arya.investmenttracker.domain.model.ChartPoint
import dev.arya.investmenttracker.domain.model.ResolvedDailyPnl

@Composable
fun WealthLineChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    emptyMessage: String = "Insufficient data — record at least 2 daily closing valuations to view chart."
) {
    if (points.size < 2) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    val modelProducer = remember { CartesianChartModelProducer() }
    val valuesRupees = remember(points) { points.map { it.valuePaise.toDouble() / 100.0 } }
    val hasGaps = remember(points) { points.any { it.isMissingGapBefore } }

    LaunchedEffect(valuesRupees) {
        modelProducer.runTransaction {
            lineSeries { series(valuesRupees) }
        }
    }

    val xFormatter = remember(points) {
        CartesianValueFormatter { _, value, _ ->
            val idx = value.toInt().coerceIn(0, points.lastIndex)
            DateUtils.formatShort(points[idx].date)
        }
    }

    val yFormatter = remember {
        CartesianValueFormatter { _, value, _ ->
            CurrencyFormatter.formatCompactPaise((value * 100.0).toLong())
        }
    }

    val markerLabel = rememberTextComponent(
        color = MaterialTheme.colorScheme.inverseOnSurface,
        textSize = MaterialTheme.typography.labelSmall.fontSize
    )
    val marker = rememberDefaultCartesianMarker(label = markerLabel)

    val accessibilityText = remember(points) {
        val first = points.first()
        val last = points.last()
        "Historical chart from ${DateUtils.formatShort(first.date)} (${CurrencyFormatter.formatCompactPaise(first.valuePaise)}) to ${DateUtils.formatShort(last.date)} (${CurrencyFormatter.formatCompactPaise(last.valuePaise)})"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = accessibilityText },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ProvideVicoTheme(rememberM3VicoTheme()) {
            CartesianChartHost(
                chart = rememberCartesianChart(
                    rememberLineCartesianLayer(
                        lineProvider = LineCartesianLayer.LineProvider.series(
                            LineCartesianLayer.rememberLine(
                                fill = LineCartesianLayer.LineFill.single(fill(lineColor)),
                                areaFill = LineCartesianLayer.AreaFill.single(
                                    fill(
                                        ShaderProvider.verticalGradient(
                                            arrayOf(
                                                lineColor.copy(alpha = 0.28f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                )
                            )
                        )
                    ),
                    startAxis = VerticalAxis.rememberStart(valueFormatter = yFormatter),
                    bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = xFormatter),
                    marker = marker
                ),
                modelProducer = modelProducer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            )
        }

        if (hasGaps) {
            Text(
                text = "Note: Some dates have no recorded closing valuation; missing intervals are not interpolated.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DailyPnlBarChart(
    entries: List<ResolvedDailyPnl>,
    modifier: Modifier = Modifier,
    emptyMessage: String = "Record at least 2 daily P&L entries to visualize daily performance bars."
) {
    if (entries.size < 2) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    val semantic = LocalSemanticFinanceColors.current
    val modelProducer = remember { CartesianChartModelProducer() }
    val positiveRupees = remember(entries) {
        entries.map { if (it.netPnlPaise > 0L) it.netPnlPaise.toDouble() / 100.0 else 0.0 }
    }
    val negativeRupees = remember(entries) {
        entries.map { if (it.netPnlPaise < 0L) it.netPnlPaise.toDouble() / 100.0 else 0.0 }
    }

    LaunchedEffect(positiveRupees, negativeRupees) {
        modelProducer.runTransaction {
            columnSeries {
                series(positiveRupees)
                series(negativeRupees)
            }
        }
    }

    val xFormatter = remember(entries) {
        CartesianValueFormatter { _, value, _ ->
            val idx = value.toInt().coerceIn(0, entries.lastIndex)
            DateUtils.formatShort(entries[idx].date)
        }
    }

    val yFormatter = remember {
        CartesianValueFormatter { _, value, _ ->
            CurrencyFormatter.formatSignedCompactPaise((value * 100.0).toLong())
        }
    }

    val marker = rememberDefaultCartesianMarker(
        label = rememberTextComponent(
            color = MaterialTheme.colorScheme.inverseOnSurface,
            textSize = MaterialTheme.typography.labelSmall.fontSize
        )
    )

    ProvideVicoTheme(rememberM3VicoTheme()) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberColumnCartesianLayer(
                    columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                        rememberLineComponent(
                            fill = fill(semantic.gain),
                            thickness = 10.dp
                        ),
                        rememberLineComponent(
                            fill = fill(semantic.loss),
                            thickness = 10.dp
                        )
                    ),
                    mergeMode = { ColumnCartesianLayer.MergeMode.Stacked }
                ),
                startAxis = VerticalAxis.rememberStart(valueFormatter = yFormatter),
                bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = xFormatter),
                marker = marker
            ),
            modelProducer = modelProducer,
            modifier = modifier
                .fillMaxWidth()
                .height(200.dp)
        )
    }
}
