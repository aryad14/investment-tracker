package dev.arya.investmenttracker.ui.screens.detail

import androidx.compose.animation.animateContentSize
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.arya.investmenttracker.domain.model.ProjectionHorizon
import dev.arya.investmenttracker.ui.components.AddEditAssetSheet
import dev.arya.investmenttracker.ui.components.AnimatedRupeeText
import dev.arya.investmenttracker.ui.components.AssetTypeBadge
import dev.arya.investmenttracker.ui.components.ChangeBadge
import dev.arya.investmenttracker.ui.components.Formatters
import dev.arya.investmenttracker.ui.components.LogValuationSheet
import dev.arya.investmenttracker.ui.components.TrendLineChart
import dev.arya.investmenttracker.ui.theme.AppIcons
import dev.arya.investmenttracker.ui.theme.ExpressiveMotion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetDetailScreen(
    viewModel: AssetDetailViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showLogSheet by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.isMissing) {
        if (state.isMissing) {
            onBack()
        }
    }

    val perf = state.performance ?: return
    val projection = state.projection

    if (showLogSheet) {
        LogValuationSheet(
            assetName = perf.asset.name,
            currentValue = perf.currentValue,
            onDismiss = { showLogSheet = false },
            onSave = { date, value, delta, note ->
                viewModel.logValuation(date, value, delta, note)
                showLogSheet = false
            }
        )
    }

    if (showEditSheet) {
        AddEditAssetSheet(
            existingAsset = perf.asset,
            onDismiss = { showEditSheet = false },
            onSave = { updated, _ ->
                viewModel.updateAsset(updated)
                showEditSheet = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Asset?") },
            text = { Text("Remove ${perf.asset.name} and all its daily valuation logs? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAsset()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(perf.asset.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = AppIcons.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showEditSheet = true }) {
                        Icon(imageVector = AppIcons.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(imageVector = AppIcons.Delete, contentDescription = "Delete")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AssetTypeBadge(type = perf.asset.type)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = perf.asset.type.displayName,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                if (!perf.asset.symbol.isNullOrBlank()) {
                                    Text(
                                        text = perf.asset.symbol,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                    )
                                }
                            }
                            Button(
                                onClick = { showLogSheet = true },
                                shape = CircleShape
                            ) {
                                Text("Log Today")
                            }
                        }

                        AnimatedRupeeText(
                            targetAmount = perf.currentValue,
                            style = MaterialTheme.typography.displaySmall
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ChangeBadge(
                                changeAmount = perf.totalGain,
                                changePercent = perf.totalGainPercent
                            )
                            Text(
                                text = "Invested ${Formatters.currency(perf.effectiveInvestedAmount)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PeriodStatPill(
                                label = "Daily",
                                value = Formatters.signedPercent(perf.dailyDelta.changePercent),
                                modifier = Modifier.weight(1f)
                            )
                            PeriodStatPill(
                                label = "Weekly",
                                value = Formatters.signedPercent(perf.weeklyDelta.changePercent),
                                modifier = Modifier.weight(1f)
                            )
                            PeriodStatPill(
                                label = "Monthly",
                                value = Formatters.signedPercent(perf.monthlyDelta.changePercent),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (projection != null) {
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Trend & Projection",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Est. ${String.format("%.1f%%", projection.annualizedRateUsed)}/yr",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ProjectionHorizon.entries.forEach { horizon ->
                                    FilterChip(
                                        selected = state.selectedHorizon == horizon,
                                        onClick = { viewModel.selectHorizon(horizon) },
                                        label = { Text(horizon.label) },
                                        shape = CircleShape
                                    )
                                }
                            }

                            TrendLineChart(
                                historyPoints = perf.historyPoints,
                                projectedPoints = projection.points
                            )

                            Surface(
                                modifier = Modifier.animateContentSize(ExpressiveMotion.spatialSpring()),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Projected in ${projection.horizon.label}",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        AnimatedRupeeText(
                                            targetAmount = projection.projectedValue,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    ChangeBadge(
                                        changeAmount = projection.projectedGain,
                                        changePercent = projection.projectedGainPercent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daily Valuation Logs (${state.logsReversed.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            if (state.logsReversed.isEmpty()) {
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
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No daily logs yet",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Tap 'Log Today' to record daily values and build automatic performance trends.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.logsReversed, key = { it.id }) { log ->
                    Card(
                        modifier = Modifier.animateItem(
                            fadeInSpec = ExpressiveMotion.effectsTween(),
                            placementSpec = ExpressiveMotion.offsetSpring()
                        ),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = Formatters.fullDate(log.date),
                                    style = MaterialTheme.typography.labelLarge
                                )
                                if (log.investedDelta > 0.0) {
                                    Text(
                                        text = "+${Formatters.currency(log.investedDelta)} added",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (!log.note.isNullOrBlank()) {
                                    Text(
                                        text = log.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = Formatters.currency(log.value),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { viewModel.deleteValuation(log.id) }) {
                                    Icon(
                                        imageVector = AppIcons.Delete,
                                        contentDescription = "Delete log",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PeriodStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
