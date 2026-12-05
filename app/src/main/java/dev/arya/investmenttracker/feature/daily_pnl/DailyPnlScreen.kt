package dev.arya.investmenttracker.feature.daily_pnl

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import dev.arya.investmenttracker.core.ui.AnimatedRupeeAmount
import dev.arya.investmenttracker.core.ui.DailyPnlBarChart
import dev.arya.investmenttracker.core.ui.ExpressiveSectionHeader
import dev.arya.investmenttracker.core.ui.MetricStatCard
import dev.arya.investmenttracker.core.ui.PnlStatusPill
import dev.arya.investmenttracker.domain.model.DailyPnlSource
import dev.arya.investmenttracker.domain.model.Investment
import dev.arya.investmenttracker.domain.model.MetricValue
import dev.arya.investmenttracker.domain.model.ResolvedDailyPnl
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun DailyPnlScreen(
    showRecordDialogTrigger: Boolean = false,
    onConsumeRecordTrigger: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: DailyPnlViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalAppHaptics.current
    val reducedMotion = LocalReducedMotion.current
    val semantic = LocalSemanticFinanceColors.current

    var showRecordSheet by remember(showRecordDialogTrigger) { mutableStateOf(showRecordDialogTrigger) }
    var monthDirection by remember { mutableIntStateOf(1) }

    if (showRecordSheet) {
        RecordDailyPnlSheet(
            initialDate = state.selectedDate,
            investments = state.investments,
            existingRecord = state.selectedDayRecord,
            onDismiss = {
                showRecordSheet = false
                onConsumeRecordTrigger()
            },
            onSavePortfolio = { date, pnlPaise, closingPaise, notes ->
                haptics.confirm()
                viewModel.savePortfolioDailyPnl(date, pnlPaise, closingPaise, notes)
                showRecordSheet = false
                onConsumeRecordTrigger()
            },
            onSaveInvestment = { invId, date, pnlPaise, closingPaise, notes ->
                haptics.confirm()
                viewModel.saveInvestmentDailyPnl(invId, date, pnlPaise, closingPaise, notes)
                showRecordSheet = false
                onConsumeRecordTrigger()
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
                    Text("Daily P&L", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = state.activePortfolioName.ifBlank { "Portfolio" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showRecordSheet = true },
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.Add, null, Modifier.padding(end = 6.dp))
                    Text("Record")
                }
            }
        }

        item {
            MonthlyCumulativeHeaderCard(
                month = state.currentMonth,
                stats = state.monthStats,
                showDecimals = state.preferences.showDecimals
            )
        }

        item {
            var dragDelta by remember { mutableFloatStateOf(0f) }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(state.currentMonth) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragDelta > 70f) {
                                    monthDirection = -1
                                    haptics.tick()
                                    viewModel.previousMonth()
                                } else if (dragDelta < -70f) {
                                    monthDirection = 1
                                    haptics.tick()
                                    viewModel.nextMonth()
                                }
                                dragDelta = 0f
                            },
                            onHorizontalDrag = { _, amount -> dragDelta += amount }
                        )
                    },
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            monthDirection = -1
                            haptics.tick()
                            viewModel.previousMonth()
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous Month")
                        }
                        Text(
                            text = DateUtils.formatMonthYear(state.currentMonth),
                            style = MaterialTheme.typography.titleLarge
                        )
                        IconButton(onClick = {
                            monthDirection = 1
                            haptics.tick()
                            viewModel.nextMonth()
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next Month")
                        }
                    }

                    AnimatedContent(
                        targetState = state.currentMonth,
                        transitionSpec = {
                            (slideInHorizontally(ExpressiveMotion.offsetSpring(reducedMotion)) { monthDirection * it / 4 } +
                                fadeIn(ExpressiveMotion.metricTween(reducedMotion)))
                                .togetherWith(
                                    slideOutHorizontally(ExpressiveMotion.offsetSpring(reducedMotion)) { -monthDirection * it / 4 } +
                                        fadeOut(ExpressiveMotion.metricTween(reducedMotion, 150))
                                )
                        },
                        label = "calendarMonthTransition"
                    ) { month ->
                        MonthlyCalendarGrid(
                            month = month,
                            selectedDate = state.selectedDate,
                            resolvedByDate = state.resolvedByDate,
                            onSelectDate = {
                                haptics.tick()
                                viewModel.selectDate(it)
                            }
                        )
                    }

                    Text(
                        text = "Green = Profit • Red = Loss • Neutral = ₹0 recorded • Blank = Not recorded",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            SelectedDayDetailCard(
                date = state.selectedDate,
                record = state.selectedDayRecord,
                investmentNames = state.investmentNamesById,
                showDecimals = state.preferences.showDecimals,
                onRecordOrEdit = { showRecordSheet = true },
                onDeletePortfolioEntry = viewModel::deletePortfolioSnapshot,
                onDeleteInvestmentEntry = viewModel::deleteInvestmentSnapshot
            )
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
                        title = "Daily P&L Chart",
                        subtitle = DateUtils.formatMonthYear(state.currentMonth)
                    )
                    DailyPnlBarChart(entries = state.monthEntries)
                }
            }
        }

        item {
            val stats = state.monthStats
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpressiveSectionHeader(
                    title = "Daily Statistics",
                    subtitle = "${stats.totalRecordedDays} recorded • ${stats.missingDaysInMonth} missing"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatCard(
                        label = "Win Rate",
                        value = when (val w = stats.winRatePercent) {
                            is MetricValue.Available -> "${w.value.toPlainString()}%"
                            is MetricValue.InsufficientData -> "Insufficient data"
                        },
                        supportingText = "${stats.profitableDays}W / ${stats.lossMakingDays}L / ${stats.neutralDays} flat",
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Longest Streaks",
                        value = "${stats.longestProfitStreak}W / ${stats.longestLossStreak}L",
                        supportingText = "Consecutive days",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatCard(
                        label = "Avg Daily Profit",
                        value = when (val p = stats.averageDailyProfitPaise) {
                            is MetricValue.Available -> CurrencyFormatter.formatSignedPaise(p.value, state.preferences.showDecimals)
                            is MetricValue.InsufficientData -> "Insufficient data"
                        },
                        valueColor = semantic.gain,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Avg Daily Loss",
                        value = when (val l = stats.averageDailyLossPaise) {
                            is MetricValue.Available -> CurrencyFormatter.formatSignedPaise(l.value, state.preferences.showDecimals)
                            is MetricValue.InsufficientData -> "Insufficient data"
                        },
                        valueColor = semantic.loss,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatCard(
                        label = "Best Day",
                        value = stats.bestDay?.let { CurrencyFormatter.formatSignedPaise(it.netPnlPaise, state.preferences.showDecimals) }
                            ?: "Insufficient data",
                        supportingText = stats.bestDay?.let { DateUtils.formatShort(it.date) },
                        valueColor = semantic.gain,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Worst Day",
                        value = stats.worstDay?.let { CurrencyFormatter.formatSignedPaise(it.netPnlPaise, state.preferences.showDecimals) }
                            ?: "Insufficient data",
                        supportingText = stats.worstDay?.let { DateUtils.formatShort(it.date) },
                        valueColor = semantic.loss,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item { Spacer(Modifier.height(76.dp)) }
    }
}

@Composable
private fun MonthlyCumulativeHeaderCard(
    month: YearMonth,
    stats: dev.arya.investmenttracker.domain.model.DailyStatsSummary,
    showDecimals: Boolean
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${DateUtils.formatMonthYear(month)} Cumulative P&L",
                    style = MaterialTheme.typography.labelLarge
                )
                AnimatedRupeeAmount(
                    paise = stats.monthlyCumulativePnlPaise,
                    style = MaterialTheme.typography.headlineLarge,
                    signed = true,
                    showDecimals = showDecimals
                )
                Text(
                    text = "${stats.profitableDays} green • ${stats.lossMakingDays} red • ${stats.missingDaysInMonth} unrecorded",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            PnlStatusPill(pnlPaise = stats.monthlyCumulativePnlPaise, compactAmount = true)
        }
    }
}

@Composable
private fun MonthlyCalendarGrid(
    month: YearMonth,
    selectedDate: LocalDate,
    resolvedByDate: Map<LocalDate, ResolvedDailyPnl>,
    onSelectDate: (LocalDate) -> Unit
) {
    val firstDay = month.atDay(1)
    val startOffset = (firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val daysInMonth = month.lengthOfMonth()
    val totalCells = startOffset + daysInMonth
    val rows = (totalCells + 6) / 7

    val weekdayLabels = listOf("M", "T", "W", "T", "F", "S", "S")

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        for (r in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (c in 0 until 7) {
                    val cellIdx = r * 7 + c
                    val dayNum = cellIdx - startOffset + 1
                    if (dayNum < 1 || dayNum > daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(0.92f))
                    } else {
                        val date = month.atDay(dayNum)
                        val record = resolvedByDate[date]
                        CalendarDayCell(
                            date = date,
                            record = record,
                            isSelected = date == selectedDate,
                            onClick = { onSelectDate(date) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    record: ResolvedDailyPnl?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticFinanceColors.current
    val reducedMotion = LocalReducedMotion.current
    val hasRecord = record != null && record.source != DailyPnlSource.NONE

    val (bg, fg) = when {
        !hasRecord -> MaterialTheme.colorScheme.surface to MaterialTheme.colorScheme.onSurface
        record!!.netPnlPaise > 0L -> semantic.gainContainer to semantic.onGainContainer
        record.netPnlPaise < 0L -> semantic.lossContainer to semantic.onLossContainer
        else -> semantic.neutralContainer to semantic.neutral
    }

    val scale by animateFloatAsState(
        targetValue = if (isSelected && !reducedMotion) 1.05f else 1f,
        animationSpec = ExpressiveMotion.selectionSpring(reducedMotion),
        label = "dayScale"
    )

    val a11y = buildString {
        append(DateUtils.formatFull(date))
        if (hasRecord) {
            append(", P&L ${CurrencyFormatter.formatSignedPaise(record!!.netPnlPaise)}")
        } else {
            append(", no record")
        }
    }

    Surface(
        modifier = modifier
            .aspectRatio(0.92f)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(onClick = onClick)
            .semantics { contentDescription = a11y },
        shape = RoundedCornerShape(12.dp),
        color = bg,
        contentColor = fg,
        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "${date.dayOfMonth}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
            if (hasRecord) {
                Text(
                    text = CurrencyFormatter.formatSignedCompactPaise(record!!.netPnlPaise).replace("₹", ""),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

@Composable
private fun SelectedDayDetailCard(
    date: LocalDate,
    record: ResolvedDailyPnl?,
    investmentNames: Map<String, String>,
    showDecimals: Boolean,
    onRecordOrEdit: () -> Unit,
    onDeletePortfolioEntry: (String) -> Unit,
    onDeleteInvestmentEntry: (String) -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(ExpressiveMotion.cardSpring(reducedMotion)),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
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
                    Text(
                        text = DateUtils.formatFull(date),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = record?.source?.label ?: "No entry recorded for this day",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onRecordOrEdit) {
                    Text(if (record == null) "Record P&L" else "Add / Edit")
                }
            }

            if (record != null && record.source != DailyPnlSource.NONE) {
                PnlStatusPill(pnlPaise = record.netPnlPaise, showDecimals = showDecimals)
                record.closingValuePaise?.let { closing ->
                    Text(
                        text = "Closing Portfolio Value: ${CurrencyFormatter.formatPaise(closing, showDecimals)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                record.portfolioEntry?.let { pEntry ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Portfolio-Level Entry (Authoritative)", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = CurrencyFormatter.formatSignedPaise(pEntry.dailyPnlPaise, showDecimals) +
                                        if (pEntry.notes.isNotBlank()) " • ${pEntry.notes}" else "",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            IconButton(onClick = { onDeletePortfolioEntry(pEntry.id) }) {
                                Icon(Icons.Rounded.Delete, "Delete portfolio P&L entry")
                            }
                        }
                    }
                }

                if (record.investmentEntries.isNotEmpty()) {
                    Text(
                        text = if (record.portfolioEntry != null) {
                            "Individual Investment Entries (Not double-counted):"
                        } else {
                            "Individual Investment Entries (Summed):"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    record.investmentEntries.forEach { iEntry ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = investmentNames[iEntry.investmentId] ?: "Holding",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(
                                        text = CurrencyFormatter.formatSignedPaise(iEntry.dailyPnlPaise, showDecimals) +
                                            if (iEntry.notes.isNotBlank()) " • ${iEntry.notes}" else "",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                IconButton(onClick = { onDeleteInvestmentEntry(iEntry.id) }) {
                                    Icon(Icons.Rounded.Delete, "Delete investment P&L entry")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordDailyPnlSheet(
    initialDate: LocalDate,
    investments: List<Investment>,
    existingRecord: ResolvedDailyPnl?,
    onDismiss: () -> Unit,
    onSavePortfolio: (LocalDate, Long, Long?, String) -> Unit,
    onSaveInvestment: (String, LocalDate, Long, Long?, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = Portfolio, 1 = Investment
    var selectedInvestmentId by remember { mutableStateOf(investments.firstOrNull()?.id ?: "") }
    var showInvMenu by remember { mutableStateOf(false) }

    var pnlText by remember {
        mutableStateOf(
            existingRecord?.portfolioEntry?.dailyPnlPaise?.let {
                CurrencyFormatter.paiseToRupees(it).stripTrailingZeros().toPlainString()
            } ?: ""
        )
    }
    var closingText by remember {
        mutableStateOf(
            existingRecord?.portfolioEntry?.closingValuePaise?.let {
                CurrencyFormatter.paiseToRupees(it).stripTrailingZeros().toPlainString()
            } ?: ""
        )
    }
    var notes by remember { mutableStateOf(existingRecord?.portfolioEntry?.notes ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Record P&L • ${DateUtils.formatFull(initialDate)}",
                style = MaterialTheme.typography.headlineSmall
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = modeIndex == 0,
                    onClick = { modeIndex = 0; error = null },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    label = { Text("Portfolio-Level") }
                )
                SegmentedButton(
                    selected = modeIndex == 1,
                    onClick = { modeIndex = 1; error = null },
                    enabled = investments.isNotEmpty(),
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    label = { Text("Individual Asset") }
                )
            }

            Text(
                text = if (modeIndex == 0) {
                    "Mode A: Portfolio-level P&L overrides per-asset sums for this date to prevent double-counting."
                } else {
                    "Mode B: Individual investment P&L updates that holding's closing valuation."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (modeIndex == 1 && investments.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = showInvMenu,
                    onExpandedChange = { showInvMenu = !showInvMenu }
                ) {
                    OutlinedTextField(
                        value = investments.firstOrNull { it.id == selectedInvestmentId }?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Select Investment") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showInvMenu) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = showInvMenu, onDismissRequest = { showInvMenu = false }) {
                        investments.forEach { inv ->
                            DropdownMenuItem(
                                text = { Text(inv.name) },
                                onClick = { selectedInvestmentId = inv.id; showInvMenu = false }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = pnlText,
                onValueChange = { pnlText = it; error = null },
                label = { Text("Daily Profit or Loss (₹) *") },
                prefix = { Text("₹ ") },
                placeholder = { Text("e.g. 2450 or -1120") },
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
                            error = "Enter a valid P&L amount."
                            return@Button
                        }
                        val closing = CurrencyFormatter.parseRupeesToPaise(closingText)
                        if (modeIndex == 0) {
                            onSavePortfolio(initialDate, pnl, closing, notes.trim())
                        } else {
                            if (selectedInvestmentId.isBlank()) {
                                error = "Select an investment."
                                return@Button
                            }
                            onSaveInvestment(selectedInvestmentId, initialDate, pnl, closing, notes.trim())
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) { Text("Save P&L") }
            }
        }
    }
}
