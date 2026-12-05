package dev.arya.investmenttracker.feature.transactions

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import dev.arya.investmenttracker.core.ui.ConfirmDestructiveDialog
import dev.arya.investmenttracker.core.ui.ExpressiveEmptyStateCard
import dev.arya.investmenttracker.domain.model.Investment
import dev.arya.investmenttracker.domain.model.Transaction
import dev.arya.investmenttracker.domain.model.TransactionType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionLedgerScreen(
    onBack: () -> Unit,
    viewModel: TransactionLedgerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalAppHaptics.current

    var editingTx by remember { mutableStateOf<Transaction?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Transaction?>(null) }

    if (deleteTarget != null) {
        ConfirmDestructiveDialog(
            title = "Delete Transaction?",
            message = "Deleting this ${deleteTarget!!.type.label} transaction will recalculate your investment cost basis.",
            onConfirm = {
                haptics.rejectOrDestructive()
                viewModel.deleteTransaction(deleteTarget!!.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }

    if (showSheet && state.investments.isNotEmpty()) {
        TransactionEditorSheet(
            investments = state.investments,
            existing = editingTx,
            defaultInvestmentId = state.filterInvestmentId ?: state.investments.first().id,
            onDismiss = { showSheet = false; editingTx = null },
            onSave = { invId, type, date, qty, price, amount, charges, notes ->
                haptics.confirm()
                viewModel.upsertTransaction(
                    existingId = editingTx?.id,
                    investmentId = invId,
                    type = type,
                    date = date,
                    quantityMicros = qty,
                    pricePaise = price,
                    amountPaise = amount,
                    chargesPaise = charges,
                    notes = notes
                )
                showSheet = false
                editingTx = null
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transaction Ledger") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (state.investments.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { editingTx = null; showSheet = true },
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Transaction")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearch,
                    placeholder = { Text("Search transactions...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (state.filterInvestmentId != null) {
                item {
                    FilterChip(
                        selected = true,
                        onClick = viewModel::clearInvestmentFilter,
                        label = { Text("Filtered: ${state.investmentNamesById[state.filterInvestmentId] ?: "Asset"} (Tap to clear)") },
                        shape = CircleShape
                    )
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
                        selected = state.filterType == null,
                        onClick = { viewModel.selectFilterType(null) },
                        label = { Text("All Types") },
                        shape = CircleShape
                    )
                    TransactionType.entries.forEach { t ->
                        FilterChip(
                            selected = state.filterType == t,
                            onClick = { viewModel.selectFilterType(if (state.filterType == t) null else t) },
                            label = { Text(t.label) },
                            shape = CircleShape
                        )
                    }
                }
            }

            if (state.transactions.isEmpty()) {
                item {
                    ExpressiveEmptyStateCard(
                        icon = Icons.Rounded.SwapHoriz,
                        title = "No Transactions Recorded",
                        subtitle = if (state.investments.isEmpty()) {
                            "Add an investment first before recording buy, sell, dividend, or interest transactions."
                        } else {
                            "Record buys, sells, dividends, interest, fees, or deposits to track exact cost basis and realized P&L."
                        },
                        primaryLabel = if (state.investments.isEmpty()) "Back" else "Add Transaction",
                        onPrimaryClick = {
                            if (state.investments.isEmpty()) onBack()
                            else { editingTx = null; showSheet = true }
                        }
                    )
                }
            } else {
                items(state.transactions, key = { it.id }) { tx ->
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
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${tx.type.label} • ${state.investmentNamesById[tx.investmentId] ?: "Holding"}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = buildString {
                                        append(DateUtils.formatFull(tx.date))
                                        tx.quantityMicros?.let { append(" • Qty ${CurrencyFormatter.microsToString(it)}") }
                                        if (tx.chargesPaise > 0) append(" • Fee ${CurrencyFormatter.formatPaise(tx.chargesPaise)}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (tx.notes.isNotBlank()) {
                                    Text(tx.notes, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyFormatter.formatPaise(tx.amountPaise),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row {
                                    IconButton(onClick = { editingTx = tx; showSheet = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                                    }
                                    IconButton(onClick = { deleteTarget = tx }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TransactionEditorSheet(
    investments: List<Investment>,
    existing: Transaction?,
    defaultInvestmentId: String,
    onDismiss: () -> Unit,
    onSave: (String, TransactionType, LocalDate, Long?, Long?, Long, Long, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedInvId by remember { mutableStateOf(existing?.investmentId ?: defaultInvestmentId) }
    var selectedType by remember { mutableStateOf(existing?.type ?: TransactionType.BUY) }
    var date by remember { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var qtyText by remember { mutableStateOf(existing?.quantityMicros?.let { CurrencyFormatter.microsToString(it) } ?: "") }
    var priceText by remember { mutableStateOf(existing?.pricePaise?.let { CurrencyFormatter.paiseToRupees(it).stripTrailingZeros().toPlainString() } ?: "") }
    var amountText by remember { mutableStateOf(existing?.amountPaise?.let { CurrencyFormatter.paiseToRupees(it).stripTrailingZeros().toPlainString() } ?: "") }
    var chargesText by remember { mutableStateOf(existing?.chargesPaise?.takeIf { it > 0 }?.let { CurrencyFormatter.paiseToRupees(it).stripTrailingZeros().toPlainString() } ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var showInvMenu by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = pickerState) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "Record Transaction" else "Edit Transaction",
                style = MaterialTheme.typography.headlineSmall
            )

            ExposedDropdownMenuBox(
                expanded = showInvMenu,
                onExpandedChange = { showInvMenu = !showInvMenu }
            ) {
                OutlinedTextField(
                    value = investments.firstOrNull { it.id == selectedInvId }?.name ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Investment") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showInvMenu) },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = showInvMenu, onDismissRequest = { showInvMenu = false }) {
                    investments.forEach { inv ->
                        DropdownMenuItem(
                            text = { Text(inv.name) },
                            onClick = { selectedInvId = inv.id; showInvMenu = false }
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TransactionType.entries.forEach { t ->
                    FilterChip(
                        selected = selectedType == t,
                        onClick = { selectedType = t },
                        label = { Text(t.label) },
                        shape = CircleShape
                    )
                }
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.CalendarMonth, null)
                Text("  Date: ${DateUtils.formatFull(date)}")
            }

            if (selectedType.supportsQuantity) {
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
                label = { Text("Amount (₹) *") },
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
                            error = "Enter a valid non-negative amount."
                            return@Button
                        }
                        onSave(
                            selectedInvId,
                            selectedType,
                            date,
                            CurrencyFormatter.parseQuantityToMicros(qtyText),
                            CurrencyFormatter.parseRupeesToPaise(priceText),
                            amt,
                            CurrencyFormatter.parseRupeesToPaise(chargesText) ?: 0L,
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
