package dev.arya.investmenttracker.feature.reports

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.arya.investmenttracker.core.common.DateUtils
import dev.arya.investmenttracker.core.designsystem.LocalAppHaptics
import dev.arya.investmenttracker.domain.model.ExportFormat
import dev.arya.investmenttracker.domain.model.ReportType
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    onBack: () -> Unit,
    viewModel: ReportsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalAppHaptics.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatus()
        }
    }

    val saveToDeviceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(state.selectedFormat.mimeType)
    ) { destUri ->
        val srcFile = state.lastGeneratedFile
        if (destUri != null && srcFile != null) {
            runCatching {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    srcFile.inputStream().use { input -> input.copyTo(out) }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reports & Exports") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Portfolio: ${state.activePortfolio?.name ?: "None"}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Period: ${DateUtils.formatFull(state.startDate)} – ${DateUtils.formatFull(state.endDate)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val today = LocalDate.now()
                            FilterChip(
                                selected = state.startDate == today.withDayOfMonth(1),
                                onClick = { viewModel.setDateRange(today.withDayOfMonth(1), today) },
                                label = { Text("This Month") },
                                shape = CircleShape
                            )
                            FilterChip(
                                selected = state.startDate == today.minusMonths(3),
                                onClick = { viewModel.setDateRange(today.minusMonths(3), today) },
                                label = { Text("3 Months") },
                                shape = CircleShape
                            )
                            FilterChip(
                                selected = state.startDate == DateUtils.financialYearStart(today, state.preferences.financialYearStartMonth),
                                onClick = {
                                    viewModel.setDateRange(
                                        DateUtils.financialYearStart(today, state.preferences.financialYearStartMonth),
                                        today
                                    )
                                },
                                label = { Text("Current FY") },
                                shape = CircleShape
                            )
                            FilterChip(
                                selected = state.startDate == LocalDate.of(2000, 1, 1),
                                onClick = { viewModel.setDateRange(LocalDate.of(2000, 1, 1), today) },
                                label = { Text("All Time") },
                                shape = CircleShape
                            )
                        }
                    }
                }
            }

            item {
                Text("Select Format", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportFormat.entries.forEach { format ->
                        FilterChip(
                            selected = state.selectedFormat == format,
                            onClick = { haptics.tick(); viewModel.selectFormat(format) },
                            label = { Text(format.label) },
                            shape = CircleShape
                        )
                    }
                }
            }

            item {
                Text("Report Type", style = MaterialTheme.typography.titleMedium)
            }

            items(ReportType.entries) { type ->
                Card(
                    onClick = { haptics.tick(); viewModel.selectReportType(type) },
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = if (state.selectedReportType == type) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = state.selectedReportType == type,
                            onClick = { viewModel.selectReportType(type) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(type.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                type.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        haptics.confirm()
                        viewModel.generateReport()
                    },
                    enabled = !state.isGenerating && state.activePortfolio != null,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (state.isGenerating) {
                        CircularProgressIndicator()
                    } else {
                        Icon(Icons.Rounded.PictureAsPdf, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Generate ${state.selectedFormat.label}")
                    }
                }
            }

            if (state.lastGeneratedFile != null && state.lastGeneratedUri != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = state.selectedFormat.mimeType
                                    putExtra(Intent.EXTRA_STREAM, state.lastGeneratedUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Report"))
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Share, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                        OutlinedButton(
                            onClick = {
                                saveToDeviceLauncher.launch(state.lastGeneratedFile!!.name)
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Save Copy")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
