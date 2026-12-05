package dev.arya.investmenttracker.feature.goals

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import dev.arya.investmenttracker.core.designsystem.ExpressiveMotion
import dev.arya.investmenttracker.core.designsystem.LocalAppHaptics
import dev.arya.investmenttracker.core.designsystem.LocalReducedMotion
import dev.arya.investmenttracker.core.ui.ConfirmDestructiveDialog
import dev.arya.investmenttracker.core.ui.ExpressiveEmptyStateCard
import dev.arya.investmenttracker.domain.model.FinancialGoal
import dev.arya.investmenttracker.domain.model.GoalProjection
import dev.arya.investmenttracker.domain.model.MetricValue
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    onBack: () -> Unit,
    viewModel: GoalsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalAppHaptics.current
    var showEditor by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<FinancialGoal?>(null) }
    var deleteTarget by remember { mutableStateOf<FinancialGoal?>(null) }

    if (deleteTarget != null) {
        ConfirmDestructiveDialog(
            title = "Delete Goal?",
            message = "Remove '${deleteTarget!!.name}' from your financial goals?",
            onConfirm = {
                haptics.rejectOrDestructive()
                viewModel.deleteGoal(deleteTarget!!.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }

    if (showEditor) {
        GoalEditorSheet(
            existing = editingGoal,
            onDismiss = { showEditor = false; editingGoal = null },
            onSave = { name, cat, target, current, date, bps, notes ->
                haptics.confirm()
                viewModel.upsertGoal(editingGoal, name, cat, target, current, date, bps, notes)
                showEditor = false
                editingGoal = null
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Financial Goals") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingGoal = null; showEditor = true },
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Goal")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.goals.isEmpty()) {
                item {
                    ExpressiveEmptyStateCard(
                        icon = Icons.Rounded.Flag,
                        title = "No Financial Goals Yet",
                        subtitle = "Create goals for Retirement, House Purchase, Child Education, Emergency Fund, Travel, or custom targets.",
                        primaryLabel = "Create First Goal",
                        onPrimaryClick = { editingGoal = null; showEditor = true }
                    )
                }
            } else {
                items(state.goals, key = { it.goal.id }) { projection ->
                    GoalCard(
                        projection = projection,
                        showDecimals = state.preferences.showDecimals,
                        onEdit = { editingGoal = projection.goal; showEditor = true },
                        onDelete = { deleteTarget = projection.goal }
                    )
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
}

@Composable
private fun GoalCard(
    projection: GoalProjection,
    showDecimals: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val goal = projection.goal
    val reducedMotion = LocalReducedMotion.current
    val animatedProgress by animateFloatAsState(
        targetValue = (projection.progressPercent.toFloat() / 100f).coerceIn(0f, 1f),
        animationSpec = ExpressiveMotion.metricTween(reducedMotion, durationMs = 450),
        label = "goalProgress"
    )

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(goal.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${goal.categoryLabel} • Target: ${DateUtils.formatFull(goal.targetDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Edit Goal") }
                    IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, "Delete Goal") }
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${CurrencyFormatter.formatPaise(goal.currentAmountPaise, showDecimals)} saved",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${projection.progressPercent.toPlainString()}% of ${CurrencyFormatter.formatPaise(goal.targetAmountPaise, showDecimals)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Remaining: ${CurrencyFormatter.formatPaise(projection.remainingPaise, showDecimals)} (${projection.monthsRemaining} mo left)",
                        style = MaterialTheme.typography.labelMedium
                    )
                    val monthlyStr = when (val req = projection.requiredMonthlySavingsAssumedReturnPaise) {
                        is MetricValue.Available -> CurrencyFormatter.formatPaise(req.value, showDecimals) + "/mo"
                        is MetricValue.InsufficientData -> req.reason
                    }
                    val zeroReturnStr = when (val z = projection.requiredMonthlySavingsZeroReturnPaise) {
                        is MetricValue.Available -> CurrencyFormatter.formatPaise(z.value, showDecimals) + "/mo"
                        is MetricValue.InsufficientData -> "—"
                    }
                    Text(
                        text = "Est. Monthly Savings: $monthlyStr (0% baseline: $zeroReturnStr)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = projection.assumptionNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (goal.notes.isNotBlank()) {
                Text(goal.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun GoalEditorSheet(
    existing: FinancialGoal?,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Long, LocalDate, Int, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val categories = listOf("Retirement", "House Purchase", "Child Education", "Emergency Fund", "Vehicle Purchase", "Travel", "Custom")
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.categoryLabel ?: "Emergency Fund") }
    var targetText by remember { mutableStateOf(existing?.targetAmountPaise?.let { CurrencyFormatter.paiseToRupees(it).stripTrailingZeros().toPlainString() } ?: "") }
    var currentText by remember { mutableStateOf(existing?.currentAmountPaise?.let { CurrencyFormatter.paiseToRupees(it).stripTrailingZeros().toPlainString() } ?: "0") }
    var rateText by remember { mutableStateOf(existing?.expectedAnnualReturnBps?.let { (it / 100.0).toString() } ?: "10") }
    var targetDate by remember { mutableStateOf(existing?.targetDate ?: LocalDate.now().plusYears(3)) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = targetDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        targetDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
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
                text = if (existing == null) "Create Financial Goal" else "Edit Financial Goal",
                style = MaterialTheme.typography.headlineSmall
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                        shape = CircleShape
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                label = { Text("Goal Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = targetText,
                onValueChange = { targetText = it; error = null },
                label = { Text("Target Amount (₹) *") },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = currentText,
                onValueChange = { currentText = it },
                label = { Text("Current Saved Amount (₹)") },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = rateText,
                onValueChange = { rateText = it },
                label = { Text("Assumed Annual Return % (Not guaranteed)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = { showDatePicker = true },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.CalendarMonth, null)
                Text("  Target Date: ${DateUtils.formatFull(targetDate)}")
            }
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
                        val target = CurrencyFormatter.parseRupeesToPaise(targetText)
                        val cur = CurrencyFormatter.parseRupeesToPaise(currentText) ?: 0L
                        if (name.trim().isEmpty() || target == null || target <= 0L) {
                            error = "Enter a valid goal name and positive target amount."
                            return@Button
                        }
                        val bps = CurrencyFormatter.parsePercentToBps(rateText) ?: 1000
                        onSave(name, category, target, cur, targetDate, bps, notes)
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) { Text("Save Goal") }
            }
        }
    }
}
