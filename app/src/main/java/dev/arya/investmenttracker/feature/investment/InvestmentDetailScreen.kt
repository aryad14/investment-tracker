package dev.arya.investmenttracker.feature.investment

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.arya.investmenttracker.core.common.CurrencyFormatter
import dev.arya.investmenttracker.core.common.DateUtils
import dev.arya.investmenttracker.core.designsystem.LocalAppHaptics
import dev.arya.investmenttracker.core.designsystem.LocalSemanticFinanceColors
import dev.arya.investmenttracker.core.ui.AnimatedRupeeAmount
import dev.arya.investmenttracker.core.ui.CategoryAvatar
import dev.arya.investmenttracker.core.ui.ConfirmDestructiveDialog
import dev.arya.investmenttracker.core.ui.ExpressiveSectionHeader
import dev.arya.investmenttracker.core.ui.MetricStatCard
import dev.arya.investmenttracker.core.ui.PnlStatusPill
import dev.arya.investmenttracker.core.ui.WealthLineChart
import dev.arya.investmenttracker.domain.model.MetricValue
import dev.arya.investmenttracker.domain.model.TransactionType
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InvestmentDetailScreen(
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onOpenLedger: (String) -> Unit,
    viewModel: InvestmentDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalAppHaptics.current
    val semantic = LocalSemanticFinanceColors.current

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRecordPnlSheet by remember { mutableStateOf(false) }
    var showAddTxSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.isMissing) {
        if (state.isMissing) onBack()
    }

    val summary = state.summary ?: return
    val inv = summary.investment
    val showDecimals = state.preferences.showDecimals

    if (showDeleteDialog) {
        ConfirmDestructiveDialog(
            title = "Delete ${inv.name}?",
            message = "This removes the holding, its transactions, and its daily snapshots permanently.",
            onConfirm = {
                haptics.rejectOrDestructive()
                showDeleteDialog = false
                viewModel.deleteInvestment()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    if (showRecordPnlSheet) {
        QuickInvestmentPnlSheet(
            investmentName = inv.name,
            currentClosingPaise = summary.currentValuePaise,
            onDismiss = { showRecordPnlSheet = false },
            onSave = { date, pnlPaise, closingPaise, notes ->
                haptics.confirm()
                viewModel.recordDailyPnl(date, pnlPaise, closingPaise, notes)
                showRecordPnlSheet = false
            }
        )
    }

    if (showAddTxSheet) {
        QuickAddTransactionSheet(
            investmentName = inv.name,
            onDismiss = { showAddTxSheet = false },
            onSave = { type, date, qty, price, amount, charges, notes ->
                haptics.confirm()
                viewModel.addTransaction(type, date, qty, price, amount, charges, notes)
                showAddTxSheet = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(inv.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onEdit(inv.id) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = {
                        haptics.tick()
                        viewModel.toggleArchive()
                    }) {
                        Icon(
                            imageVector = if (inv.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                            contentDescription = if (inv.isArchived) "Unarchive" else "Archive"
                        )
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete")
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
                            CategoryAvatar(category = summary.category)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(summary.category.name, style = MaterialTheme.typography.labelLarge)
                                inv.symbol?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (inv.isArchived) {
                                AssistChip(onClick = {}, label = { Text("Archived") })
                            }
                        }

                        AnimatedRupeeAmount(
                            paise = summary.currentValuePaise,
                            style = MaterialTheme.typography.displaySmall,
                            showDecimals = showDecimals
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PnlStatusPill(
                                pnlPaise = summary.unrealizedPnlPaise,
                                percent = summary.absoluteReturnPercent,
                                showDecimals = showDecimals
                            )
                            Text(
                                text = "Cost Basis: ${CurrencyFormatter.formatPaise(summary.costBasisPaise, showDecimals)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showRecordPnlSheet = true },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CalendarToday, null, Modifier.padding(end = 6.dp))
                                Text("Record P&L")
                            }
                            FilledTonalButton(
                                onClick = { showAddTxSheet = true },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, null, Modifier.padding(end = 6.dp))
                                Text("Add Tx")
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricStatCard(
                            label = "XIRR (Annualized)",
                            value = when (val x = summary.xirrPercent) {
                                is MetricValue.Available -> CurrencyFormatter.formatPercent(x.value)
                                is MetricValue.InsufficientData -> "Insufficient data"
                            },
                            supportingText = "Dated cash flows",
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatCard(
                            label = "CAGR",
                            value = when (val c = summary.cagrPercent) {
                                is MetricValue.Available -> CurrencyFormatter.formatPercent(c.value)
                                is MetricValue.InsufficientData -> "Insufficient data"
                            },
                            supportingText = "${summary.holdingDays} day(s) held",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricStatCard(
                            label = "Realized P&L",
                            value = CurrencyFormatter.formatSignedPaise(summary.realizedPnlPaise, showDecimals),
                            valueColor = if (summary.realizedPnlPaise > 0) semantic.gain else if (summary.realizedPnlPaise < 0) semantic.loss else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatCard(
                            label = "Dividends & Interest",
                            value = CurrencyFormatter.formatPaise(summary.totalIncomePaise, showDecimals),
                            valueColor = if (summary.totalIncomePaise > 0) semantic.gain else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricStatCard(
                            label = "Today's P&L",
                            value = when (val t = summary.todayPnlPaise) {
                                is MetricValue.Available -> CurrencyFormatter.formatSignedPaise(t.value, showDecimals)
                                is MetricValue.InsufficientData -> "No record"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatCard(
                            label = if (summary.currentQuantityMicros != null) "Qty / Avg Cost" else "Charges & Taxes",
                            value = if (summary.currentQuantityMicros != null) {
                                CurrencyFormatter.microsToString(summary.currentQuantityMicros)
                            } else {
                                CurrencyFormatter.formatPaise(summary.totalChargesPaise, showDecimals)
                            },
                            supportingText = summary.averageCostPerUnitPaise?.let {
                                "Avg: ${CurrencyFormatter.formatPaise(it, showDecimals)}"
                            },
                            modifier = Modifier.weight(1f)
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
                        ExpressiveSectionHeader(
                            title = "Historical Valuation",
                            subtitle = "User-recorded closing values"
                        )
                        WealthLineChart(
                            points = state.chartPoints,
                            emptyMessage = "Record at least 2 closing valuations via 'Record P&L' to view historical performance."
                        )
                    }
                }
            }

            if (inv.notes.isNotBlank() || inv.tags.isNotEmpty()) {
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
                            Text("Notes & Tags", style = MaterialTheme.typography.titleMedium)
                            if (inv.notes.isNotBlank()) {
                                Text(inv.notes, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (inv.tags.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    inv.tags.forEach { tag ->
                                        AssistChip(onClick = {}, label = { Text(tag) })
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                ExpressiveSectionHeader(
                    title = "Transaction History (${state.transactions.size})",
                    trailingActionLabel = "Full Ledger",
                    onTrailingClick = { onOpenLedger(inv.id) }
                )
            }

            if (state.transactions.isEmpty()) {
                item {
                    Text(
                        text = "No transactions recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(state.transactions.take(6), key = { it.id }) { tx ->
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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.type.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = DateUtils.formatFull(tx.date) +
                                        if (tx.notes.isNotBlank()) " • ${tx.notes}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = CurrencyFormatter.formatPaise(tx.amountPaise, showDecimals),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickInvestmentPnlSheet(
    investmentName: String,
    currentClosingPaise: Long,
    onDismiss: () -> Unit,
    onSave: (LocalDate, Long, Long?, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    var pnlText by remember { mutableStateOf("") }
    var closingText by remember {
        mutableStateOf(CurrencyFormatter.paiseToRupees(currentClosingPaise).stripTrailingZeros().toPlainString())
    }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Record Investment Daily P&L", style = MaterialTheme.typography.headlineSmall)
            Text(investmentName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedDate == today,
                    onClick = { selectedDate = today },
                    label = { Text("Today") },
                    shape = CircleShape
                )
                FilterChip(
                    selected = selectedDate == today.minusDays(1),
                    onClick = { selectedDate = today.minusDays(1) },
                    label = { Text("Yesterday") },
                    shape = CircleShape
                )
            }

            OutlinedTextField(
                value = pnlText,
                onValueChange = { pnlText = it; error = null },
                label = { Text("Daily Profit or Loss (₹) *") },
                prefix = { Text("₹ ") },
                placeholder = { Text("e.g. 1250 or -450") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = closingText,
                onValueChange = { closingText = it },
                label = { Text("Closing Value (₹) (Optional)") },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val pnl = CurrencyFormatter.parseRupeesToPaise(pnlText)
                        if (pnl == null) {
                            error = "Enter a valid P&L amount (use - for loss)."
                            return@Button
                        }
                        val closing = CurrencyFormatter.parseRupeesToPaise(closingText)
                        onSave(selectedDate, pnl, closing, notes.trim())
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) { Text("Save") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun QuickAddTransactionSheet(
    investmentName: String,
    onDismiss: () -> Unit,
    onSave: (TransactionType, LocalDate, Long?, Long?, Long, Long, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember { mutableStateOf(TransactionType.BUY) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var qtyText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var chargesText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Add Transaction", style = MaterialTheme.typography.headlineSmall)
            Text(investmentName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    TransactionType.BUY,
                    TransactionType.SELL,
                    TransactionType.ADDITIONAL_INVESTMENT,
                    TransactionType.WITHDRAWAL,
                    TransactionType.DIVIDEND,
                    TransactionType.INTEREST,
                    TransactionType.FEES
                ).forEach { txType ->
                    FilterChip(
                        selected = type == txType,
                        onClick = { type = txType },
                        label = { Text(txType.label) },
                        shape = CircleShape
                    )
                }
            }

            if (type.supportsQuantity) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Price (₹)") },
                        prefix = { Text("₹ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; error = null },
                label = { Text("Total Amount (₹) *") },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = chargesText,
                onValueChange = { chargesText = it },
                label = { Text("Charges / Brokerage / Tax (₹)") },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val amt = CurrencyFormatter.parseRupeesToPaise(amountText)
                        if (amt == null || amt < 0L) {
                            error = "Enter a valid amount."
                            return@Button
                        }
                        val charges = CurrencyFormatter.parseRupeesToPaise(chargesText) ?: 0L
                        onSave(
                            type,
                            date,
                            CurrencyFormatter.parseQuantityToMicros(qtyText),
                            CurrencyFormatter.parseRupeesToPaise(priceText),
                            amt,
                            charges,
                            notes.trim()
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) { Text("Save") }
            }
        }
    }
}
