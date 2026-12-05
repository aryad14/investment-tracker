package dev.arya.investmenttracker.ui.screens.assets

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.arya.investmenttracker.domain.model.AssetPerformance
import dev.arya.investmenttracker.domain.model.AssetType
import dev.arya.investmenttracker.ui.components.AddEditAssetSheet
import dev.arya.investmenttracker.ui.components.AssetCard
import dev.arya.investmenttracker.ui.components.ExpressiveEmptyState
import dev.arya.investmenttracker.ui.components.LogValuationSheet
import dev.arya.investmenttracker.ui.theme.ExpressiveMotion

@Composable
fun AssetsScreen(
    viewModel: AssetsViewModel,
    onAssetClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddSheet by remember { mutableStateOf(false) }
    var logTarget by remember { mutableStateOf<AssetPerformance?>(null) }

    if (showAddSheet) {
        AddEditAssetSheet(
            onDismiss = { showAddSheet = false },
            onSave = { asset, initialVal ->
                viewModel.addOrUpdateAsset(asset, initialVal)
                showAddSheet = false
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Assets",
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    text = "${state.totalCount} investments tracked locally",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                placeholder = { Text("Search stocks, funds, FDs...") },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.selectedType == null,
                    onClick = { viewModel.selectType(null) },
                    label = { Text("All") },
                    shape = CircleShape
                )
                AssetType.entries.forEach { type ->
                    FilterChip(
                        selected = state.selectedType == type,
                        onClick = { viewModel.selectType(type) },
                        label = { Text(type.displayName) },
                        shape = CircleShape
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssetSortOption.entries.forEach { option ->
                    FilterChip(
                        selected = state.sortOption == option,
                        onClick = { viewModel.selectSortOption(option) },
                        label = { Text(option.label) },
                        shape = CircleShape
                    )
                }
            }
        }

        if (state.items.isEmpty()) {
            item {
                ExpressiveEmptyState(
                    title = if (state.totalCount == 0) "No Assets Yet" else "No Matching Assets",
                    subtitle = if (state.totalCount == 0) {
                        "Add your first stock, mutual fund, SIP, or FD to start logging daily values."
                    } else {
                        "Try clearing your search or category filter."
                    },
                    primaryLabel = "Add Asset",
                    onPrimaryClick = { showAddSheet = true }
                )
            }
        } else {
            items(state.items, key = { it.asset.id }) { perf ->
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
