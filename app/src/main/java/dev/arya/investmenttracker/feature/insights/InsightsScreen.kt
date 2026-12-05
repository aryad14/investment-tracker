package dev.arya.investmenttracker.feature.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.arya.investmenttracker.core.common.CurrencyFormatter
import dev.arya.investmenttracker.core.common.DateUtils
import dev.arya.investmenttracker.core.designsystem.LocalAppHaptics
import dev.arya.investmenttracker.core.designsystem.LocalSemanticFinanceColors
import dev.arya.investmenttracker.core.ui.AllocationDonutChart
import dev.arya.investmenttracker.core.ui.CategoryAvatar
import dev.arya.investmenttracker.core.ui.DailyPnlBarChart
import dev.arya.investmenttracker.core.ui.ExpressiveEmptyStateCard
import dev.arya.investmenttracker.core.ui.ExpressiveSectionHeader
import dev.arya.investmenttracker.core.ui.MetricStatCard
import dev.arya.investmenttracker.core.ui.PnlStatusPill
import dev.arya.investmenttracker.core.ui.WealthLineChart
import dev.arya.investmenttracker.domain.model.ChartPeriod
import dev.arya.investmenttracker.domain.model.MetricValue

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    onOpenGoals: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenInvestment: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InsightsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalAppHaptics.current
    val semantic = LocalSemanticFinanceColors.current
    val showDecimals = state.preferences.showDecimals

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
                    Text("Insights", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = state.activePortfolioName.ifBlank { "Portfolio Analytics" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = onOpenGoals, shape = CircleShape) {
                        Icon(Icons.Rounded.Flag, null, Modifier.padding(end = 4.dp))
                        Text("Goals")
                    }
                    FilledTonalButton(onClick = onOpenReports, shape = CircleShape) {
                        Icon(Icons.Rounded.Assessment, null, Modifier.padding(end = 4.dp))
                        Text("Reports")
                    }
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                InsightsTab.entries.forEachIndexed { idx, tab ->
                    SegmentedButton(
                        selected = state.selectedTab == tab,
                        onClick = {
                            haptics.tick()
                            viewModel.selectTab(tab)
                        },
                        shape = SegmentedButtonDefaults.itemShape(idx, InsightsTab.entries.size),
                        label = { Text(tab.label) }
                    )
                }
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChartPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = state.selectedPeriod == period,
                        onClick = {
                            haptics.tick()
                            viewModel.selectPeriod(period)
                        },
                        label = { Text(period.label) },
                        shape = CircleShape
                    )
                }
            }
        }

        val overview = state.overview
        if (overview == null || overview.totalInvestmentsCount == 0) {
            item {
                ExpressiveEmptyStateCard(
                    icon = Icons.Rounded.Insights,
                    title = "Insufficient Analytics Data",
                    subtitle = "Add investments and log daily valuations to unlock XIRR, CAGR, drawdown, period comparisons, and category attribution.",
                    primaryLabel = "Open Goals",
                    onPrimaryClick = onOpenGoals,
                    secondaryLabel = "View Reports",
                    onSecondaryClick = onOpenReports
                )
            }
        } else {
            when (state.selectedTab) {
                InsightsTab.PERFORMANCE -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricStatCard(
                                    label = "Absolute Return",
                                    value = when (val r = overview.overallReturnPercent) {
                                        is MetricValue.Available -> CurrencyFormatter.formatPercent(r.value)
                                        is MetricValue.InsufficientData -> "Insufficient data"
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                MetricStatCard(
                                    label = "Portfolio XIRR",
                                    value = when (val x = overview.xirrPercent) {
                                        is MetricValue.Available -> CurrencyFormatter.formatPercent(x.value)
                                        is MetricValue.InsufficientData -> "Insufficient data"
                                    },
                                    infoTooltip = "Extended Internal Rate of Return computed iteratively across dated cash flows and terminal valuation.",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricStatCard(
                                    label = "Portfolio CAGR",
                                    value = when (val c = overview.cagrPercent) {
                                        is MetricValue.Available -> CurrencyFormatter.formatPercent(c.value)
                                        is MetricValue.InsufficientData -> "Insufficient data"
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                MetricStatCard(
                                    label = "Max Drawdown",
                                    value = when (val d = overview.maxDrawdownPercent) {
                                        is MetricValue.Available -> CurrencyFormatter.formatPercent(d.value)
                                        is MetricValue.InsufficientData -> "Insufficient data"
                                    },
                                    infoTooltip = "Largest peak-to-trough decline across user-recorded closing portfolio valuations.",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    item {
                        ExpressiveSectionHeader(title = "Period Comparisons")
                    }

                    items(state.comparisons) { comp ->
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(comp.title, style = MaterialTheme.typography.titleMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(comp.currentLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = CurrencyFormatter.formatSignedPaise(comp.currentValuePaise, showDecimals),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(comp.previousLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = if (comp.hasPreviousData) {
                                                CurrencyFormatter.formatSignedPaise(comp.previousValuePaise, showDecimals)
                                            } else {
                                                "Insufficient data"
                                            },
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                }
                                if (comp.hasPreviousData) {
                                    PnlStatusPill(pnlPaise = comp.deltaPaise, showDecimals = showDecimals)
                                }
                            }
                        }
                    }

                    if (state.investmentSummaries.size >= 2) {
                        item {
                            InvestmentComparisonCard(
                                summaries = state.investmentSummaries,
                                leftId = state.compareLeftId,
                                rightId = state.compareRightId,
                                showDecimals = showDecimals,
                                onSelectPair = viewModel::selectComparePair
                            )
                        }
                    }
                }

                InsightsTab.DAILY -> {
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
                                ExpressiveSectionHeader(
                                    title = "Cumulative P&L Curve",
                                    subtitle = "Net P&L progression over ${state.selectedPeriod.label}"
                                )
                                WealthLineChart(
                                    points = state.cumulativePnlChart,
                                    emptyMessage = "Record at least 2 daily P&L entries in this period to view cumulative P&L."
                                )
                            }
                        }
                    }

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
                                ExpressiveSectionHeader(title = "Daily P&L Trend")
                                DailyPnlBarChart(entries = state.dailyTimeline)
                            }
                        }
                    }

                    item {
                        val ds = state.dailyStats
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricStatCard(
                                label = "Profitable vs Loss Days",
                                value = "${ds.profitableDays} vs ${ds.lossMakingDays}",
                                supportingText = when (val w = ds.winRatePercent) {
                                    is MetricValue.Available -> "Win Rate: ${w.value.toPlainString()}%"
                                    else -> null
                                },
                                modifier = Modifier.weight(1f)
                            )
                            MetricStatCard(
                                label = "Best / Worst Day",
                                value = ds.bestDay?.let { DateUtils.formatShort(it.date) } ?: "Insufficient data",
                                supportingText = ds.bestDay?.let {
                                    "Best: ${CurrencyFormatter.formatSignedCompactPaise(it.netPnlPaise)}"
                                },
                                valueColor = semantic.gain,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                InsightsTab.ALLOCATION -> {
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
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ExpressiveSectionHeader(title = "Category Allocation & Contribution")
                                AllocationDonutChart(
                                    allocations = overview.allocations,
                                    compactCurrency = state.preferences.compactCurrency
                                )
                            }
                        }
                    }

                    items(overview.allocations, key = { it.category.id }) { slice ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CategoryAvatar(category = slice.category)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(slice.category.name, style = MaterialTheme.typography.titleSmall)
                                    val contrib = when (val c = slice.profitContributionPercent) {
                                        is MetricValue.Available -> "Return Contrib: ${CurrencyFormatter.formatPercent(c.value)}"
                                        is MetricValue.InsufficientData -> "Return Contrib: Insufficient data"
                                    }
                                    Text(contrib, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${slice.allocationPercent.toPlainString()}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(CurrencyFormatter.formatPaise(slice.currentValuePaise, showDecimals), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    item {
                        ExpressiveSectionHeader(title = "Top Profit & Loss Contributors")
                    }

                    items(state.investmentSummaries, key = { it.investment.id }) { item ->
                        Card(
                            onClick = { onOpenInvestment(item.investment.id) },
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.investment.name, style = MaterialTheme.typography.titleSmall)
                                    Text(item.category.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                PnlStatusPill(
                                    pnlPaise = item.netProfitPaise,
                                    percent = item.absoluteReturnPercent,
                                    showDecimals = showDecimals
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvestmentComparisonCard(
    summaries: List<dev.arya.investmenttracker.domain.model.InvestmentValuationSummary>,
    leftId: String?,
    rightId: String?,
    showDecimals: Boolean,
    onSelectPair: (String, String) -> Unit
) {
    val left = summaries.firstOrNull { it.investment.id == leftId } ?: summaries.first()
    val right = summaries.firstOrNull { it.investment.id == rightId } ?: summaries.last()
    var showLeftMenu by remember { mutableStateOf(false) }
    var showRightMenu by remember { mutableStateOf(false) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Compare Two Investments", style = MaterialTheme.typography.titleMedium)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = showLeftMenu,
                    onExpandedChange = { showLeftMenu = !showLeftMenu },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = left.investment.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Asset A") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(showLeftMenu) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = showLeftMenu, onDismissRequest = { showLeftMenu = false }) {
                        summaries.forEach { s ->
                            DropdownMenuItem(
                                text = { Text(s.investment.name) },
                                onClick = { onSelectPair(s.investment.id, right.investment.id); showLeftMenu = false }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = showRightMenu,
                    onExpandedChange = { showRightMenu = !showRightMenu },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = right.investment.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Asset B") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(showRightMenu) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = showRightMenu, onDismissRequest = { showRightMenu = false }) {
                        summaries.forEach { s ->
                            DropdownMenuItem(
                                text = { Text(s.investment.name) },
                                onClick = { onSelectPair(left.investment.id, s.investment.id); showRightMenu = false }
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(CurrencyFormatter.formatPaise(left.currentValuePaise, showDecimals), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    PnlStatusPill(pnlPaise = left.unrealizedPnlPaise, percent = left.absoluteReturnPercent, compactAmount = true)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(CurrencyFormatter.formatPaise(right.currentValuePaise, showDecimals), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    PnlStatusPill(pnlPaise = right.unrealizedPnlPaise, percent = right.absoluteReturnPercent, compactAmount = true)
                }
            }
        }
    }
}
