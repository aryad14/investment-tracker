package dev.arya.investmenttracker.feature.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.arya.investmenttracker.core.common.CurrencyFormatter
import dev.arya.investmenttracker.core.common.DateUtils
import dev.arya.investmenttracker.core.designsystem.ExpressiveMotion
import dev.arya.investmenttracker.core.designsystem.LocalAppHaptics
import dev.arya.investmenttracker.core.designsystem.LocalReducedMotion
import dev.arya.investmenttracker.core.designsystem.LocalSemanticFinanceColors
import dev.arya.investmenttracker.core.ui.AllocationDonutChart
import dev.arya.investmenttracker.core.ui.AnimatedRupeeAmount
import dev.arya.investmenttracker.core.ui.ExpressiveEmptyStateCard
import dev.arya.investmenttracker.core.ui.ExpressiveSectionHeader
import dev.arya.investmenttracker.core.ui.MetricStatCard
import dev.arya.investmenttracker.core.ui.PnlStatusPill
import dev.arya.investmenttracker.core.ui.WealthLineChart
import dev.arya.investmenttracker.domain.model.ChartPeriod
import dev.arya.investmenttracker.domain.model.MetricValue
import dev.arya.investmenttracker.domain.model.PortfolioOverviewSummary
import dev.arya.investmenttracker.domain.model.RecentActivityItem
import dev.arya.investmenttracker.domain.model.RecentActivityKind

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    onAddInvestment: () -> Unit,
    onRecordDailyPnl: () -> Unit,
    onAddTransaction: () -> Unit,
    onViewReports: () -> Unit,
    onOpenInvestment: (String) -> Unit,
    onOpenGoals: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalAppHaptics.current
    val reducedMotion = LocalReducedMotion.current
    var showPortfolioMenu by remember { mutableStateOf(false) }
    var showAdvancedMetrics by remember { mutableStateOf(false) }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = {
            haptics.tick()
            viewModel.refresh()
        },
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Personal Wealth",
                            style = MaterialTheme.typography.headlineLarge
                        )
                        if (state.activePortfolio?.isDemoData == true) {
                            Text(
                                text = "Demo Mode • Sample data only",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        } else {
                            Text(
                                text = "Offline Manual Ledger",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Box {
                        AssistChip(
                            onClick = { showPortfolioMenu = true },
                            label = {
                                Text(
                                    text = state.activePortfolio?.name ?: "Portfolio",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Switch portfolio",
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            shape = CircleShape
                        )
                        DropdownMenu(
                            expanded = showPortfolioMenu,
                            onDismissRequest = { showPortfolioMenu = false }
                        ) {
                            state.portfolios.forEach { portfolio ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (portfolio.isDemoData) "${portfolio.name} [Demo]" else portfolio.name
                                        )
                                    },
                                    onClick = {
                                        haptics.tick()
                                        viewModel.selectPortfolio(portfolio.id)
                                        showPortfolioMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            val overview = state.overview
            if (overview == null || overview.totalInvestmentsCount == 0) {
                item {
                    ExpressiveEmptyStateCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "Your Portfolio is Empty",
                        subtitle = "Add your first manual investment (Indian Stocks, Mutual Funds, FD, PPF, Gold, etc.) or record a daily P&L snapshot to unlock analytics.",
                        primaryLabel = "Add Investment",
                        onPrimaryClick = onAddInvestment,
                        secondaryLabel = "Record Daily P&L",
                        onSecondaryClick = onRecordDailyPnl
                    )
                }
            } else {
                item {
                    HeroWealthSummaryCard(
                        overview = overview,
                        compact = state.preferences.compactCurrency,
                        showDecimals = state.preferences.showDecimals,
                        showAdvanced = showAdvancedMetrics,
                        onToggleAdvanced = {
                            haptics.tick()
                            showAdvancedMetrics = !showAdvancedMetrics
                        }
                    )
                }

                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(onClick = onAddInvestment, shape = CircleShape) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Investment")
                        }
                        FilledTonalButton(onClick = onRecordDailyPnl, shape = CircleShape) {
                            Icon(Icons.Rounded.CalendarToday, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Record P&L")
                        }
                        FilledTonalButton(onClick = onAddTransaction, shape = CircleShape) {
                            Icon(Icons.Rounded.SwapHoriz, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Transaction")
                        }
                        FilledTonalButton(onClick = onViewReports, shape = CircleShape) {
                            Icon(Icons.Rounded.Assessment, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reports")
                        }
                    }
                }

                item {
                    var dragDelta by remember { mutableFloatStateOf(0f) }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(state.selectedPeriod) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (dragDelta > 60f) {
                                            haptics.tick()
                                            viewModel.stepPeriod(forward = false)
                                        } else if (dragDelta < -60f) {
                                            haptics.tick()
                                            viewModel.stepPeriod(forward = true)
                                        }
                                        dragDelta = 0f
                                    },
                                    onHorizontalDrag = { _, amount -> dragDelta += amount }
                                )
                            },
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
                                title = "Performance Overview",
                                subtitle = "User-recorded closing valuations • Swipe or tap period",
                                infoTooltip = "Shows historical portfolio closing values recorded in Daily P&L. Missing intervals are never fabricated."
                            )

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

                            WealthLineChart(points = state.chartPoints)
                        }
                    }
                }

                if (overview.allocations.isNotEmpty()) {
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
                                ExpressiveSectionHeader(
                                    title = "Portfolio Allocation",
                                    subtitle = "Tap any category to inspect allocation",
                                    trailingActionLabel = "Goals",
                                    onTrailingClick = onOpenGoals
                                )
                                AllocationDonutChart(
                                    allocations = overview.allocations,
                                    compactCurrency = state.preferences.compactCurrency
                                )
                            }
                        }
                    }
                }

                item {
                    QuickStatisticsSection(
                        overview = overview,
                        showDecimals = state.preferences.showDecimals,
                        onOpenInvestment = onOpenInvestment
                    )
                }

                if (state.recentActivity.isNotEmpty()) {
                    item {
                        ExpressiveSectionHeader(
                            title = "Recent Activity",
                            subtitle = "Latest manual entries"
                        )
                    }
                    items(state.recentActivity, key = { it.id }) { activity ->
                        RecentActivityRow(
                            item = activity,
                            showDecimals = state.preferences.showDecimals,
                            onClick = { activity.targetInvestmentId?.let(onOpenInvestment) },
                            modifier = Modifier.animateItem(
                                fadeInSpec = ExpressiveMotion.metricTween(reducedMotion),
                                placementSpec = ExpressiveMotion.offsetSpring(reducedMotion)
                            )
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(76.dp)) }
            }
        }
    }
}

@Composable
private fun HeroWealthSummaryCard(
    overview: PortfolioOverviewSummary,
    compact: Boolean,
    showDecimals: Boolean,
    showAdvanced: Boolean,
    onToggleAdvanced: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val semantic = LocalSemanticFinanceColors.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(ExpressiveMotion.cardSpring(reducedMotion)),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Current Portfolio Value",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Text(
                        text = "Manual Valuation",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            AnimatedRupeeAmount(
                paise = overview.totalCurrentValuePaise,
                style = MaterialTheme.typography.displayMedium,
                compact = compact,
                showDecimals = showDecimals
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PnlStatusPill(
                    pnlPaise = overview.totalUnrealizedPnlPaise,
                    percent = overview.overallReturnPercent,
                    compactAmount = compact,
                    showDecimals = showDecimals
                )
                Text(
                    text = "Invested: ${CurrencyFormatter.formatPaise(overview.totalInvestedCapitalPaise, showDecimals, compact)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PeriodMiniCard(
                    label = "Today P&L",
                    metric = overview.todayPnlPaise,
                    showDecimals = showDecimals,
                    modifier = Modifier.weight(1f)
                )
                PeriodMiniCard(
                    label = "This Month",
                    metric = overview.monthlyPnlPaise,
                    showDecimals = showDecimals,
                    modifier = Modifier.weight(1f)
                )
                PeriodMiniCard(
                    label = "Current FY",
                    metric = overview.fyPnlPaise,
                    showDecimals = showDecimals,
                    modifier = Modifier.weight(1f)
                )
            }

            TextButton(
                onClick = onToggleAdvanced,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(if (showAdvanced) "Hide Return Breakdown" else "Show XIRR, Income & Realized P&L")
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text("Portfolio XIRR", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = when (val x = overview.xirrPercent) {
                                        is MetricValue.Available -> CurrencyFormatter.formatPercent(x.value)
                                        is MetricValue.InsufficientData -> "Insufficient data"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text("Dividends & Interest", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = CurrencyFormatter.formatPaise(overview.totalIncomePaise, showDecimals),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.gain
                                )
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Realized P&L (Closed/Partial Sales)", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = CurrencyFormatter.formatSignedPaise(overview.totalRealizedPnlPaise, showDecimals),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodMiniCard(
    label: String,
    metric: MetricValue<Long>,
    showDecimals: Boolean,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticFinanceColors.current
    val (displayText, color) = when (metric) {
        is MetricValue.Available -> {
            val c = when {
                metric.value > 0L -> semantic.gain
                metric.value < 0L -> semantic.loss
                else -> MaterialTheme.colorScheme.onSurface
            }
            CurrencyFormatter.formatSignedCompactPaise(metric.value) to c
        }
        is MetricValue.InsufficientData -> "No record" to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.62f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = displayText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickStatisticsSection(
    overview: PortfolioOverviewSummary,
    showDecimals: Boolean,
    onOpenInvestment: (String) -> Unit
) {
    val semantic = LocalSemanticFinanceColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ExpressiveSectionHeader(title = "Quick Statistics")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricStatCard(
                label = "Investments",
                value = "${overview.totalInvestmentsCount}",
                supportingText = "${overview.profitableCount} profit • ${overview.lossMakingCount} loss",
                modifier = Modifier.weight(1f)
            )
            MetricStatCard(
                label = "Portfolio CAGR",
                value = when (val c = overview.cagrPercent) {
                    is MetricValue.Available -> CurrencyFormatter.formatPercent(c.value)
                    is MetricValue.InsufficientData -> "Insufficient data"
                },
                supportingText = "Requires 30+ days",
                infoTooltip = "Compound Annual Growth Rate computed from cost basis to current value over holding duration.",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val bestInv = overview.bestInvestment
            MetricStatCard(
                label = "Best Investment",
                value = bestInv?.investment?.name ?: "Insufficient data",
                supportingText = bestInv?.let {
                    when (val r = it.absoluteReturnPercent) {
                        is MetricValue.Available -> CurrencyFormatter.formatPercent(r.value)
                        else -> null
                    }
                },
                valueColor = if (bestInv != null) semantic.gain else MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = bestInv?.let { { onOpenInvestment(it.investment.id) } },
                modifier = Modifier.weight(1f)
            )
            val worstInv = overview.worstInvestment
            MetricStatCard(
                label = "Weakest Investment",
                value = worstInv?.investment?.name ?: "Insufficient data",
                supportingText = worstInv?.let {
                    when (val r = it.absoluteReturnPercent) {
                        is MetricValue.Available -> CurrencyFormatter.formatPercent(r.value)
                        else -> null
                    }
                },
                valueColor = if (worstInv != null && worstInv.unrealizedPnlPaise < 0L) semantic.loss else MaterialTheme.colorScheme.onSurface,
                onClick = worstInv?.let { { onOpenInvestment(it.investment.id) } },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricStatCard(
                label = "Best Day",
                value = overview.bestDay?.let { CurrencyFormatter.formatSignedPaise(it.netPnlPaise, showDecimals) }
                    ?: "Insufficient data",
                supportingText = overview.bestDay?.let { DateUtils.formatShort(it.date) },
                valueColor = if (overview.bestDay != null && overview.bestDay.netPnlPaise > 0) semantic.gain else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            MetricStatCard(
                label = "Worst Day",
                value = overview.worstDay?.let { CurrencyFormatter.formatSignedPaise(it.netPnlPaise, showDecimals) }
                    ?: "Insufficient data",
                supportingText = overview.worstDay?.let { DateUtils.formatShort(it.date) },
                valueColor = if (overview.worstDay != null && overview.worstDay.netPnlPaise < 0) semantic.loss else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RecentActivityRow(
    item: RecentActivityItem,
    showDecimals: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticFinanceColors.current
    val amountStr = if (item.isSignedPnl) {
        CurrencyFormatter.formatSignedPaise(item.amountPaise, showDecimals)
    } else {
        CurrencyFormatter.formatPaise(item.amountPaise, showDecimals)
    }
    val amountColor = when {
        !item.isSignedPnl -> MaterialTheme.colorScheme.onSurface
        item.amountPaise > 0L -> semantic.gain
        item.amountPaise < 0L -> semantic.loss
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        onClick = onClick,
        enabled = item.targetInvestmentId != null,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${DateUtils.formatShort(item.date)} • ${item.subtitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = amountStr,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}
