package dev.arya.investmenttracker.ui.screens.reports

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.animateContentSize
import dev.arya.investmenttracker.domain.model.AssetPeriodReportItem
import dev.arya.investmenttracker.domain.model.PeriodReport
import dev.arya.investmenttracker.domain.model.ReportPeriod
import dev.arya.investmenttracker.ui.components.AllocationBar
import dev.arya.investmenttracker.ui.components.AnimatedRupeeText
import dev.arya.investmenttracker.ui.components.AssetTypeBadge
import dev.arya.investmenttracker.ui.components.ChangeBadge
import dev.arya.investmenttracker.ui.components.Formatters
import dev.arya.investmenttracker.ui.theme.AppIcons
import dev.arya.investmenttracker.ui.theme.ExpressiveMotion

@Composable
fun ReportsScreen(
    viewModel: ReportsViewModel,
    onAssetClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Reports",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = "Daily, Weekly & Monthly performance",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (state.report != null) {
                    FilledTonalIconButton(
                        onClick = {
                            val text = viewModel.buildShareableText { Formatters.currency(it) }
                            if (text != null) {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "${state.selectedPeriod.label} Investment Report")
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Report"))
                            }
                        }
                    ) {
                        Icon(
                            imageVector = AppIcons.Share,
                            contentDescription = "Share Report",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ReportPeriod.entries.forEachIndexed { index, period ->
                    SegmentedButton(
                        selected = state.selectedPeriod == period,
                        onClick = { viewModel.selectPeriod(period) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = ReportPeriod.entries.size
                        ),
                        label = { Text(period.label) }
                    )
                }
            }
        }

        val report = state.report
        if (report == null || state.isEmpty) {
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No Report Data Yet",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Add assets and log daily values to generate Daily, Weekly, and Monthly performance summaries.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                PeriodSummaryCard(report = report)
            }

            if (report.typeBreakdown.isNotEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Category Mix",
                                style = MaterialTheme.typography.titleMedium
                            )
                            AllocationBar(allocations = report.typeBreakdown)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Asset Performance (${report.items.size})",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            items(report.items, key = { it.asset.id }) { item ->
                ReportAssetRow(
                    item = item,
                    periodLabel = report.period.label,
                    onClick = { onAssetClick(item.asset.id) },
                    modifier = Modifier.animateItem(
                        fadeInSpec = ExpressiveMotion.effectsTween(),
                        placementSpec = ExpressiveMotion.offsetSpring()
                    )
                )
            }

            item {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }
}

@Composable
private fun PeriodSummaryCard(report: PeriodReport) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "${report.period.label} Summary (${Formatters.shortDate(report.periodStartDate)} – ${Formatters.shortDate(report.asOfDate)})",
                style = MaterialTheme.typography.labelLarge
            )

            AnimatedRupeeText(
                targetAmount = report.totalEndValue,
                style = MaterialTheme.typography.displaySmall
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChangeBadge(
                    changeAmount = report.netChange,
                    changePercent = report.netChangePercent
                )
                Text(
                    text = "from ${Formatters.compactCurrency(report.totalStartValue)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                report.bestPerformer?.let { best ->
                    HighlightPill(
                        label = "Best",
                        name = best.asset.name,
                        percent = Formatters.signedPercent(best.periodChangePercent),
                        modifier = Modifier.weight(1f)
                    )
                }
                report.worstPerformer?.let { worst ->
                    HighlightPill(
                        label = "Lagging",
                        name = worst.asset.name,
                        percent = Formatters.signedPercent(worst.periodChangePercent),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightPill(
    label: String,
    name: String,
    percent: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "$label • $percent",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReportAssetRow(
    item: AssetPeriodReportItem,
    periodLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.animateContentSize(ExpressiveMotion.spatialSpring()),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AssetTypeBadge(type = item.asset.type)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.asset.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.asset.type.displayName} • ${item.logsInPeriod} log(s) in period",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = Formatters.currency(item.endValue),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$periodLabel: ${Formatters.compactCurrency(item.startValue)} → ${Formatters.compactCurrency(item.endValue)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ChangeBadge(
                    changeAmount = item.periodChange,
                    changePercent = item.periodChangePercent
                )
            }
        }
    }
}
