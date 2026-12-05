package dev.arya.investmenttracker.ui.screens.dashboard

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.arya.investmenttracker.domain.model.AssetPerformance
import dev.arya.investmenttracker.domain.model.PeriodDelta
import dev.arya.investmenttracker.ui.components.AddEditAssetSheet
import dev.arya.investmenttracker.ui.components.AllocationBar
import dev.arya.investmenttracker.ui.components.AnimatedRupeeText
import dev.arya.investmenttracker.ui.components.AssetCard
import dev.arya.investmenttracker.ui.components.ChangeBadge
import dev.arya.investmenttracker.ui.components.ExpressiveEmptyState
import dev.arya.investmenttracker.ui.components.Formatters
import dev.arya.investmenttracker.ui.components.LogValuationSheet
import dev.arya.investmenttracker.ui.components.TrendLineChart
import dev.arya.investmenttracker.ui.theme.AppIcons
import dev.arya.investmenttracker.ui.theme.ExpressiveMotion

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onAssetClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddAssetSheet by remember { mutableStateOf(false) }
    var logTarget by remember { mutableStateOf<AssetPerformance?>(null) }

    if (showAddAssetSheet) {
        AddEditAssetSheet(
            onDismiss = { showAddAssetSheet = false },
            onSave = { asset, initialValue ->
                viewModel.addAsset(asset, initialValue)
                showAddAssetSheet = false
            }
        )
    }

    logTarget?.let { target ->
        LogValuationSheet(
            assetName = target.asset.name,
            currentValue = target.currentValue,
            onDismiss = { logTarget = null },
            onSave = { date, value, delta, note ->
                viewModel.logValuation(target.asset.id, date, value, delta, note)
                logTarget = null
            }
        )
    }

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
                        text = "Portfolio",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = "Your wealth at a glance",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.ShieldLock,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Encrypted",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (state.isEmpty) {
            item {
                ExpressiveEmptyState(
                    title = "Start Tracking Your Wealth",
                    subtitle = "Add stocks, mutual funds, SIPs, or fixed deposits. Log daily values to unlock automatic trends, projections, and reports — stored encrypted on your device.",
                    primaryLabel = "Add First Asset",
                    onPrimaryClick = { showAddAssetSheet = true },
                    secondaryLabel = "Load Sample Portfolio",
                    onSecondaryClick = { viewModel.seedSamplePortfolio() }
                )
            }
        } else {
            item {
                PortfolioHeroCard(state = state)
            }

            if (state.portfolioTrajectory.size >= 2) {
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
                                text = "Portfolio Trajectory",
                                style = MaterialTheme.typography.titleMedium
                            )
                            TrendLineChart(historyPoints = state.portfolioTrajectory)
                        }
                    }
                }
            }

            if (state.summary.allocations.isNotEmpty()) {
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
                                text = "Asset Allocation",
                                style = MaterialTheme.typography.titleMedium
                            )
                            AllocationBar(allocations = state.summary.allocations)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Holdings (${state.assetPerformances.size})",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(state.assetPerformances, key = { it.asset.id }) { perf ->
                AssetCard(
                    performance = perf,
                    onClick = { onAssetClick(perf.asset.id) },
                    onLogTodayClick = { logTarget = perf },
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
private fun PortfolioHeroCard(state: DashboardUiState) {
    val summary = state.summary
    Card(
        modifier = Modifier.fillMaxWidth(),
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Net Portfolio Value",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
            AnimatedRupeeText(
                targetAmount = summary.totalCurrentValue,
                style = MaterialTheme.typography.displayMedium
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChangeBadge(
                    changeAmount = summary.totalGain,
                    changePercent = summary.totalGainPercent
                )
                Text(
                    text = "Invested ${Formatters.compactCurrency(summary.totalInvestedAmount)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DeltaTile(label = "1D", delta = summary.dailyDelta, modifier = Modifier.weight(1f))
                DeltaTile(label = "1W", delta = summary.weeklyDelta, modifier = Modifier.weight(1f))
                DeltaTile(label = "1M", delta = summary.monthlyDelta, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DeltaTile(
    label: String,
    delta: PeriodDelta,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = Formatters.signedPercent(delta.changePercent),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
