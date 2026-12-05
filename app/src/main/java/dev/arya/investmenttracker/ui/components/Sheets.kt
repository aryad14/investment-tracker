package dev.arya.investmenttracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.arya.investmenttracker.domain.model.Asset
import dev.arya.investmenttracker.domain.model.AssetType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditAssetSheet(
    existingAsset: Asset? = null,
    onDismiss: () -> Unit,
    onSave: (asset: Asset, initialCurrentValue: Double?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember { mutableStateOf(existingAsset?.type ?: AssetType.STOCK) }
    var name by remember { mutableStateOf(existingAsset?.name ?: "") }
    var symbol by remember { mutableStateOf(existingAsset?.symbol ?: "") }
    var investedText by remember {
        mutableStateOf(existingAsset?.investedAmount?.toString() ?: "")
    }
    var currentValueText by remember { mutableStateOf("") }
    var unitsText by remember { mutableStateOf(existingAsset?.units?.toString() ?: "") }
    var sipAmountText by remember {
        mutableStateOf(existingAsset?.sipMonthlyAmount?.toString() ?: "")
    }
    var expectedRateText by remember {
        mutableStateOf(existingAsset?.expectedAnnualReturnPercent?.toString() ?: "")
    }
    var notes by remember { mutableStateOf(existingAsset?.notes ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (existingAsset == null) "Add Asset" else "Edit Asset",
                style = MaterialTheme.typography.headlineSmall
            )

            Text(
                text = "Asset Category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssetType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type.displayName) },
                        shape = CircleShape
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorText = null },
                label = { Text("Asset Name *") },
                placeholder = { Text("e.g. Nifty 50 Index Fund") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = symbol,
                onValueChange = { symbol = it },
                label = { Text("Ticker / Folio / Reference (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = investedText,
                onValueChange = { investedText = it; errorText = null },
                label = { Text("Total Invested Amount (₹) *") },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (existingAsset == null) {
                OutlinedTextField(
                    value = currentValueText,
                    onValueChange = { currentValueText = it },
                    label = { Text("Current Value Today (₹) (Optional)") },
                    prefix = { Text("₹ ") },
                    placeholder = { Text("Defaults to invested amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (selectedType.supportsUnits) {
                OutlinedTextField(
                    value = unitsText,
                    onValueChange = { unitsText = it },
                    label = { Text("Units / Shares (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (selectedType.supportsSipAmount) {
                OutlinedTextField(
                    value = sipAmountText,
                    onValueChange = { sipAmountText = it },
                    label = { Text("Monthly SIP Amount (₹) (Optional)") },
                    prefix = { Text("₹ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = expectedRateText,
                onValueChange = { expectedRateText = it },
                label = { Text("Expected Annual Return % (Optional)") },
                placeholder = { Text("Default: ${selectedType.defaultExpectedReturnPercent}%") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val trimmedName = name.trim()
                        val invested = investedText.toDoubleOrNull()
                        if (trimmedName.isEmpty()) {
                            errorText = "Please enter an asset name."
                            return@Button
                        }
                        if (invested == null || invested < 0.0) {
                            errorText = "Please enter a valid invested amount."
                            return@Button
                        }
                        val initialCurrent = currentValueText.toDoubleOrNull()
                        val asset = Asset(
                            id = existingAsset?.id ?: UUID.randomUUID().toString(),
                            name = trimmedName,
                            symbol = symbol.trim().ifBlank { null },
                            type = selectedType,
                            investedAmount = invested,
                            units = unitsText.toDoubleOrNull(),
                            expectedAnnualReturnPercent = expectedRateText.toDoubleOrNull(),
                            sipMonthlyAmount = sipAmountText.toDoubleOrNull(),
                            maturityDate = existingAsset?.maturityDate,
                            createdAt = existingAsset?.createdAt ?: LocalDate.now(),
                            notes = notes.trim().ifBlank { null }
                        )
                        onSave(asset, initialCurrent)
                    },
                    modifier = Modifier.weight(1f),
                    shape = CircleShape
                ) {
                    Text(if (existingAsset == null) "Save Asset" else "Update")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogValuationSheet(
    assetName: String,
    currentValue: Double,
    onDismiss: () -> Unit,
    onSave: (date: LocalDate, value: Double, investedDelta: Double, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    var valueText by remember { mutableStateOf(currentValue.toString()) }
    var topUpText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        val initialMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Log Daily Value",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = assetName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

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
                FilterChip(
                    selected = selectedDate != today && selectedDate != today.minusDays(1),
                    onClick = { showDatePicker = true },
                    label = { Text(Formatters.shortDate(selectedDate)) },
                    shape = CircleShape
                )
            }

            OutlinedTextField(
                value = valueText,
                onValueChange = { valueText = it; errorText = null },
                label = { Text("Current Value (₹) *") },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = topUpText,
                onValueChange = { topUpText = it },
                label = { Text("Additional Investment / SIP Today (₹)") },
                prefix = { Text("₹ ") },
                placeholder = { Text("0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Note (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val parsedValue = valueText.toDoubleOrNull()
                        if (parsedValue == null || parsedValue < 0.0) {
                            errorText = "Enter a valid non-negative value."
                            return@Button
                        }
                        val delta = topUpText.toDoubleOrNull() ?: 0.0
                        onSave(selectedDate, parsedValue, delta, noteText.trim().ifBlank { null })
                    },
                    modifier = Modifier.weight(1f),
                    shape = CircleShape
                ) {
                    Text("Save Log")
                }
            }
        }
    }
}
