package dev.arya.investmenttracker.feature.portfolio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import dev.arya.investmenttracker.core.designsystem.pressableScale
import dev.arya.investmenttracker.core.ui.CategoryAvatar
import dev.arya.investmenttracker.core.ui.ExpressiveEmptyStateCard
import dev.arya.investmenttracker.core.ui.PnlStatusPill
import dev.arya.investmenttracker.domain.model.InvestmentValuationSummary

@Composable
fun PortfolioScreen(
    onOpenInvestment: (String) -> Unit,
    onAddInvestment: () -> Unit,
    onManageCategories: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PortfolioViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalAppHaptics.current
    val reducedMotion = LocalReducedMotion.current
    var showSortMenu by remember { mutableStateOf(false) }
    var showCreatePortfolioDialog by remember { mutableStateOf(false) }

    if (showCreatePortfolioDialog) {
        CreatePortfolioDialog(
            onDismiss = { showCreatePortfolioDialog = false },
            onCreate = { name, desc ->
                haptics.confirm()
                viewModel.createPortfolio(name, desc)
                showCreatePortfolioDialog = false
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Portfolios", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = "${state.investments.size} holding(s) shown",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onManageCategories) {
                    Icon(Icons.Rounded.Category, contentDescription = "Manage Categories")
                }
                IconButton(onClick = { showCreatePortfolioDialog = true }) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New Portfolio")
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
                state.portfolios.forEach { portfolio ->
                    FilterChip(
                        selected = state.activePortfolio?.id == portfolio.id,
                        onClick = {
                            haptics.tick()
                            viewModel.selectPortfolio(portfolio.id)
                        },
                        label = {
                            Text(
                                if (portfolio.isDemoData) "${portfolio.name} [Demo]" else portfolio.name
                            )
                        },
                        shape = CircleShape
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = { showCreatePortfolioDialog = true },
                    leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)) },
                    label = { Text("New Portfolio") },
                    shape = CircleShape
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearch,
                    placeholder = { Text("Search name, symbol, tag...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                )

                Box {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort investments")
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        InvestmentSortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        fontWeight = if (state.sortOption == option) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    haptics.tick()
                                    viewModel.selectSort(option)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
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
                FilterChip(
                    selected = state.selectedCategoryId == null,
                    onClick = { viewModel.selectCategory(null) },
                    label = { Text("All") },
                    shape = CircleShape
                )
                state.categories.forEach { cat ->
                    FilterChip(
                        selected = state.selectedCategoryId == cat.id,
                        onClick = {
                            haptics.tick()
                            viewModel.selectCategory(if (state.selectedCategoryId == cat.id) null else cat.id)
                        },
                        label = { Text(cat.name) },
                        shape = CircleShape
                    )
                }
                FilterChip(
                    selected = state.showArchived,
                    onClick = { viewModel.toggleShowArchived() },
                    label = { Text("Include Archived") },
                    shape = CircleShape
                )
            }
        }

        if (state.investments.isEmpty()) {
            item {
                ExpressiveEmptyStateCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "No Investments Found",
                    subtitle = "Add an investment to this portfolio or clear your search/category filters.",
                    primaryLabel = "Add Investment",
                    onPrimaryClick = onAddInvestment
                )
            }
        } else {
            items(state.investments, key = { it.investment.id }) { summary ->
                ExpandableInvestmentCard(
                    summary = summary,
                    showDecimals = state.preferences.showDecimals,
                    compact = state.preferences.compactCurrency,
                    onOpenDetails = { onOpenInvestment(summary.investment.id) },
                    modifier = Modifier.animateItem(
                        fadeInSpec = ExpressiveMotion.metricTween(reducedMotion),
                        placementSpec = ExpressiveMotion.offsetSpring(reducedMotion)
                    )
                )
            }
            item { Spacer(Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun ExpandableInvestmentCard(
    summary: InvestmentValuationSummary,
    showDecimals: Boolean,
    compact: Boolean,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    var expanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    Card(
        onClick = { expanded = !expanded },
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .pressableScale(interactionSource)
            .animateContentSize(ExpressiveMotion.cardSpring(reducedMotion)),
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
                CategoryAvatar(category = summary.category)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.investment.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(summary.category.name)
                            summary.investment.symbol?.let { append(" • $it") }
                            if (summary.investment.isArchived) append(" • Archived")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = CurrencyFormatter.formatPaise(summary.currentValuePaise, showDecimals, compact),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Basis: ${CurrencyFormatter.formatPaise(summary.costBasisPaise, false, compact)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PnlStatusPill(
                    pnlPaise = summary.unrealizedPnlPaise,
                    percent = summary.absoluteReturnPercent,
                    compactAmount = compact,
                    showDecimals = showDecimals
                )
                TextButton(onClick = onOpenDetails) {
                    Text("Open Details")
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Since", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(DateUtils.formatFull(summary.investment.investmentDate), style = MaterialTheme.typography.labelSmall)
                    }
                    if (summary.currentQuantityMicros != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Quantity", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(CurrencyFormatter.microsToString(summary.currentQuantityMicros), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (summary.totalIncomePaise > 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Dividends / Interest", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(CurrencyFormatter.formatPaise(summary.totalIncomePaise, showDecimals), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (summary.realizedPnlPaise != 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Realized P&L", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(CurrencyFormatter.formatSignedPaise(summary.realizedPnlPaise, showDecimals), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatePortfolioDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Portfolio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Portfolio Name *") },
                    placeholder = { Text("e.g. Retirement Portfolio") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } }
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        error = "Enter a portfolio name"
                    } else {
                        onCreate(name, description)
                    }
                }
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
