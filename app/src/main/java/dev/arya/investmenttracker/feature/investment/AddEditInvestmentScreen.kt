package dev.arya.investmenttracker.feature.investment

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.arya.investmenttracker.core.common.CurrencyFormatter
import dev.arya.investmenttracker.core.common.DateUtils
import dev.arya.investmenttracker.core.designsystem.LocalAppHaptics
import dev.arya.investmenttracker.domain.model.CompoundingFrequency
import dev.arya.investmenttracker.domain.model.TrackingKind
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditInvestmentScreen(
    onBack: () -> Unit,
    viewModel: AddEditInvestmentViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalAppHaptics.current

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onBack()
    }

    val existing = state.existingInvestment
    var initialized by remember(existing?.id, state.defaultPortfolioId, state.categories.size) {
        mutableStateOf(false)
    }

    var selectedPortfolioId by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var symbol by remember { mutableStateOf("") }
    var investmentDate by remember { mutableStateOf(LocalDate.now()) }
    var investedText by remember { mutableStateOf("") }
    var currentValueText by remember { mutableStateOf("") }

    // Quantity-based fields
    var quantityText by remember { mutableStateOf("") }
    var purchasePriceText by remember { mutableStateOf("") }
    var currentPriceText by remember { mutableStateOf("") }

    // Interest-based fields
    var principalText by remember { mutableStateOf("") }
    var interestRateText by remember { mutableStateOf("") }
    var maturityDate by remember { mutableStateOf<LocalDate?>(null) }
    var compounding by remember { mutableStateOf(CompoundingFrequency.QUARTERLY) }

    var tagsText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    var showPortfolioDropdown by remember { mutableStateOf(false) }
    var showCategoryDropdown by remember { mutableStateOf(false) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showMaturityPicker by remember { mutableStateOf(false) }

    LaunchedEffect(existing, state.defaultPortfolioId, state.categories) {
        if (!initialized && state.categories.isNotEmpty() && state.defaultPortfolioId != null) {
            if (existing != null) {
                selectedPortfolioId = existing.portfolioId
                selectedCategoryId = existing.categoryId
                name = existing.name
                symbol = existing.symbol ?: ""
                investmentDate = existing.investmentDate
                investedText = viewModel.formatPaiseForField(existing.initialInvestedPaise)
                currentValueText = viewModel.formatPaiseForField(existing.currentValuePaise)
                quantityText = existing.quantityMicros?.let { CurrencyFormatter.microsToString(it) } ?: ""
                purchasePriceText = viewModel.formatPaiseForField(existing.purchasePricePaise)
                currentPriceText = viewModel.formatPaiseForField(existing.currentUnitPricePaise)
                principalText = viewModel.formatPaiseForField(existing.principalPaise)
                interestRateText = existing.interestRateBps?.let {
                    java.math.BigDecimal.valueOf(it.toLong()).divide(java.math.BigDecimal(100)).stripTrailingZeros().toPlainString()
                } ?: ""
                maturityDate = existing.maturityDate
                compounding = existing.compoundingFrequency ?: CompoundingFrequency.QUARTERLY
                tagsText = existing.tags.joinToString(", ")
                notesText = existing.notes
            } else {
                selectedPortfolioId = state.defaultPortfolioId!!
                selectedCategoryId = state.categories.first().id
            }
            initialized = true
        }
    }

    if (showStartDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = investmentDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        investmentDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showStartDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = pickerState) }
    }

    if (showMaturityPicker) {
        val initDate = maturityDate ?: LocalDate.now().plusYears(1)
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showMaturityPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        maturityDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showMaturityPicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showMaturityPicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = pickerState) }
    }

    val selectedCategory = state.categories.firstOrNull { it.id == selectedCategoryId }
    val selectedPortfolio = state.portfolios.firstOrNull { it.id == selectedPortfolioId }
    val trackingKind = selectedCategory?.trackingKind ?: TrackingKind.VALUE_BASED

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Add Investment" else "Edit Investment") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ExposedDropdownMenuBox(
                expanded = showPortfolioDropdown,
                onExpandedChange = { showPortfolioDropdown = !showPortfolioDropdown }
            ) {
                OutlinedTextField(
                    value = selectedPortfolio?.name ?: "Select Portfolio",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Portfolio") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showPortfolioDropdown) },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = showPortfolioDropdown,
                    onDismissRequest = { showPortfolioDropdown = false }
                ) {
                    state.portfolios.forEach { portfolio ->
                        DropdownMenuItem(
                            text = { Text(portfolio.name) },
                            onClick = {
                                selectedPortfolioId = portfolio.id
                                showPortfolioDropdown = false
                            }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = showCategoryDropdown,
                onExpandedChange = { showCategoryDropdown = !showCategoryDropdown }
            ) {
                OutlinedTextField(
                    value = selectedCategory?.name ?: "Select Category",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Asset Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCategoryDropdown) },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = showCategoryDropdown,
                    onDismissRequest = { showCategoryDropdown = false }
                ) {
                    state.categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text("${cat.name} (${cat.assetClassGroup})") },
                            onClick = {
                                selectedCategoryId = cat.id
                                showCategoryDropdown = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorText = null },
                label = { Text("Investment Name *") },
                placeholder = { Text("e.g. HDFC Mid-Cap Opportunities") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = symbol,
                onValueChange = { symbol = it },
                label = { Text("Ticker / Folio / Account Ref (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = { showStartDatePicker = true },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.CalendarMonth, null)
                Text("  Investment Date: ${DateUtils.formatFull(investmentDate)}")
            }

            if (trackingKind == TrackingKind.QUANTITY_BASED) {
                Text(
                    text = "Quantity & Price Details",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = {
                            quantityText = it
                            val q = CurrencyFormatter.parseQuantityToMicros(it)
                            val p = CurrencyFormatter.parseRupeesToPaise(purchasePriceText)
                            val cp = CurrencyFormatter.parseRupeesToPaise(currentPriceText)
                            viewModel.computeValueFromUnit(q, p)?.let { v ->
                                investedText = viewModel.formatPaiseForField(v)
                            }
                            viewModel.computeValueFromUnit(q, cp)?.let { v ->
                                currentValueText = viewModel.formatPaiseForField(v)
                            }
                        },
                        label = { Text("Quantity / Units") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = purchasePriceText,
                        onValueChange = {
                            purchasePriceText = it
                            val q = CurrencyFormatter.parseQuantityToMicros(quantityText)
                            val p = CurrencyFormatter.parseRupeesToPaise(it)
                            viewModel.computeValueFromUnit(q, p)?.let { v ->
                                investedText = viewModel.formatPaiseForField(v)
                            }
                        },
                        label = { Text("Avg Buy Price (₹)") },
                        prefix = { Text("₹ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = currentPriceText,
                    onValueChange = {
                        currentPriceText = it
                        val q = CurrencyFormatter.parseQuantityToMicros(quantityText)
                        val cp = CurrencyFormatter.parseRupeesToPaise(it)
                        viewModel.computeValueFromUnit(q, cp)?.let { v ->
                            currentValueText = viewModel.formatPaiseForField(v)
                        }
                    },
                    label = { Text("Current Price / Unit (₹) (Optional)") },
                    prefix = { Text("₹ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (trackingKind == TrackingKind.INTEREST_BASED) {
                Text(
                    text = "Interest & Maturity Details",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = principalText,
                        onValueChange = {
                            principalText = it
                            if (investedText.isBlank()) investedText = it
                        },
                        label = { Text("Principal (₹)") },
                        prefix = { Text("₹ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = interestRateText,
                        onValueChange = { interestRateText = it },
                        label = { Text("Interest Rate % p.a.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedButton(
                    onClick = { showMaturityPicker = true },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarMonth, null)
                    Text(
                        maturityDate?.let { "  Maturity: ${DateUtils.formatFull(it)}" }
                            ?: "  Set Maturity Date (Optional)"
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompoundingFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = compounding == freq,
                            onClick = { compounding = freq },
                            label = { Text(freq.label) },
                            shape = CircleShape
                        )
                    }
                }
            }

            OutlinedTextField(
                value = investedText,
                onValueChange = { investedText = it; errorText = null },
                label = { Text("Initial Invested Amount (₹) *") },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = currentValueText,
                onValueChange = { currentValueText = it; errorText = null },
                label = { Text("Current Manual Value (₹)") },
                prefix = { Text("₹ ") },
                placeholder = { Text("Defaults to invested amount") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = tagsText,
                onValueChange = { tagsText = it },
                label = { Text("Optional Tags (comma-separated)") },
                placeholder = { Text("e.g. Core, Tax Saver, Retirement") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("Notes (Optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(visible = errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) { Text("Cancel") }

                Button(
                    onClick = {
                        if (name.trim().isEmpty()) {
                            errorText = "Investment name is required."
                            return@Button
                        }
                        val investedPaise = CurrencyFormatter.parseRupeesToPaise(investedText)
                        if (investedPaise == null || investedPaise < 0L) {
                            errorText = "Enter a valid non-negative invested amount."
                            return@Button
                        }
                        val curPaise = if (currentValueText.isBlank()) {
                            investedPaise
                        } else {
                            CurrencyFormatter.parseRupeesToPaise(currentValueText)
                        }
                        if (curPaise == null || curPaise < 0L) {
                            errorText = "Enter a valid non-negative current value."
                            return@Button
                        }
                        if (selectedPortfolioId.isBlank() || selectedCategoryId.isBlank()) {
                            errorText = "Select a portfolio and category."
                            return@Button
                        }

                        haptics.confirm()
                        viewModel.saveInvestment(
                            portfolioId = selectedPortfolioId,
                            categoryId = selectedCategoryId,
                            name = name,
                            symbol = symbol,
                            investmentDate = investmentDate,
                            initialInvestedPaise = investedPaise,
                            currentValuePaise = curPaise,
                            quantityMicros = if (trackingKind == TrackingKind.QUANTITY_BASED) {
                                CurrencyFormatter.parseQuantityToMicros(quantityText)
                            } else null,
                            purchasePricePaise = if (trackingKind == TrackingKind.QUANTITY_BASED) {
                                CurrencyFormatter.parseRupeesToPaise(purchasePriceText)
                            } else null,
                            currentUnitPricePaise = if (trackingKind == TrackingKind.QUANTITY_BASED) {
                                CurrencyFormatter.parseRupeesToPaise(currentPriceText)
                            } else null,
                            principalPaise = if (trackingKind == TrackingKind.INTEREST_BASED) {
                                CurrencyFormatter.parseRupeesToPaise(principalText) ?: investedPaise
                            } else null,
                            interestRateBps = if (trackingKind == TrackingKind.INTEREST_BASED) {
                                CurrencyFormatter.parsePercentToBps(interestRateText)
                            } else null,
                            maturityDate = if (trackingKind == TrackingKind.INTEREST_BASED) maturityDate else null,
                            compoundingFrequency = if (trackingKind == TrackingKind.INTEREST_BASED) compounding else null,
                            tagsCsv = tagsText,
                            notes = notesText
                        )
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(if (existing == null) "Save Investment" else "Update")
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
