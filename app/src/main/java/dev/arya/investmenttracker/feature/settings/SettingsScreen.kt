package dev.arya.investmenttracker.feature.settings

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.arya.investmenttracker.BuildConfig
import dev.arya.investmenttracker.core.designsystem.LocalAppHaptics
import dev.arya.investmenttracker.core.designsystem.ThemePreference

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onOpenReports: () -> Unit,
    onOpenCategories: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalAppHaptics.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showSecurityInfoDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val pending = state.pendingBackupContentToExport
        if (uri != null && pending != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pending.second.toByteArray(Charsets.UTF_8))
                }
            }
        }
        viewModel.consumePendingExport()
    }

    LaunchedEffect(state.pendingBackupContentToExport) {
        val pending = state.pendingBackupContentToExport ?: return@LaunchedEffect
        createBackupLauncher.launch(pending.first)
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (content != null) {
                viewModel.inspectBackupForRestore(content)
            }
        }
    }

    state.pendingRestorePair?.let { (_, preview) ->
        AlertDialog(
            onDismissRequest = viewModel::dismissRestorePreview,
            title = { Text(if (preview.isValid) "Restore Backup Preview" else "Invalid Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!preview.isValid) {
                        preview.validationErrors.forEach { err ->
                            Text(err, color = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        Text("Schema v${preview.schemaVersion}")
                        Text("Portfolios: ${preview.portfolioCount} (${preview.duplicatePortfolioIds} duplicate IDs)")
                        Text("Investments: ${preview.investmentCount} (${preview.duplicateInvestmentIds} duplicate IDs)")
                        Text("Transactions: ${preview.transactionCount}")
                        Text("Daily Snapshots: ${preview.dailySnapshotCount}")
                        Text("Goals: ${preview.goalCount}")
                        Text(
                            text = "Warning: 'Replace All' will overwrite existing local records. 'Merge' updates duplicates safely.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                if (preview.isValid) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { viewModel.confirmRestore(replaceExisting = false) }) {
                            Text("Merge")
                        }
                        Button(
                            onClick = {
                                haptics.rejectOrDestructive()
                                viewModel.confirmRestore(replaceExisting = true)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Text("Replace All")
                        }
                    }
                } else {
                    TextButton(onClick = viewModel::dismissRestorePreview) { Text("Close") }
                }
            },
            dismissButton = {
                if (preview.isValid) {
                    TextButton(onClick = viewModel::dismissRestorePreview) { Text("Cancel") }
                }
            }
        )
    }

    if (showSecurityInfoDialog) {
        AlertDialog(
            onDismissRequest = { showSecurityInfoDialog = false },
            title = { Text("Local Storage & Backup Encryption") },
            text = {
                Text(
                    "• Local Database: Stored in your app-private Room SQLite database on-device with Android backup disabled.\n\n" +
                        "• Biometric Lock: Uses Android BiometricPrompt + device credential to gate app access.\n\n" +
                        "• Encrypted Backups (.pwenc): Encrypted with AES-256-GCM using an Android Keystore key bound to this device. Note: Device-bound Keystore backups can only be decrypted on the same device; use Plain JSON backups for cross-device transfer."
                )
            },
            confirmButton = {
                TextButton(onClick = { showSecurityInfoDialog = false }) { Text("Close") }
            }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        SnackbarHost(snackbarHostState)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Settings", style = MaterialTheme.typography.headlineLarge)
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Appearance", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemePreference.entries.forEach { pref ->
                                FilterChip(
                                    selected = state.preferences.themePreference == pref,
                                    onClick = { haptics.tick(); viewModel.setTheme(pref) },
                                    label = { Text(pref.label) },
                                    shape = CircleShape
                                )
                            }
                        }
                        SettingSwitchRow(
                            title = "Dynamic Color",
                            subtitle = "Inherit Material You system wallpaper colors",
                            checked = state.preferences.dynamicColor,
                            onCheckedChange = viewModel::setDynamicColor
                        )
                        SettingSwitchRow(
                            title = "Compact Rupee Display",
                            subtitle = "Use Lakhs/Crores shorthand (e.g. ₹1.50L) on summaries",
                            checked = state.preferences.compactCurrency,
                            onCheckedChange = viewModel::setCompactCurrency
                        )
                        SettingSwitchRow(
                            title = "Show Paise Decimals",
                            subtitle = "Display .00 precision in currency figures",
                            checked = state.preferences.showDecimals,
                            onCheckedChange = viewModel::setShowDecimals
                        )
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Financial Year & Interactions", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = state.preferences.financialYearStartMonth == 4,
                                onClick = { viewModel.setFinancialYearStartMonth(4) },
                                label = { Text("India FY (Apr–Mar)") },
                                shape = CircleShape
                            )
                            FilterChip(
                                selected = state.preferences.financialYearStartMonth == 1,
                                onClick = { viewModel.setFinancialYearStartMonth(1) },
                                label = { Text("Calendar (Jan–Dec)") },
                                shape = CircleShape
                            )
                        }
                        SettingSwitchRow(
                            title = "Haptic Feedback",
                            subtitle = "Tactile response on saves, calendar & navigation",
                            checked = state.preferences.hapticsEnabled,
                            onCheckedChange = viewModel::setHapticsEnabled
                        )
                        SettingSwitchRow(
                            title = "Reduced Motion",
                            subtitle = "Minimize spring transitions and disable decorative motion",
                            checked = state.preferences.reducedMotion,
                            onCheckedChange = viewModel::setReducedMotion
                        )
                        SettingSwitchRow(
                            title = "Daily P&L Reminder",
                            subtitle = "Offline WorkManager reminder when today's P&L isn't logged",
                            checked = state.preferences.dailyReminderEnabled,
                            onCheckedChange = viewModel::setDailyReminder
                        )
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Security, Backup & Exports", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { showSecurityInfoDialog = true }) { Text("Security Info") }
                        }

                        SettingSwitchRow(
                            title = "Biometric / Device Lock",
                            subtitle = if (state.canUseBiometrics) {
                                "Require authentication when opening Personal Wealth"
                            } else {
                                "Set up screen lock / biometrics on device to enable"
                            },
                            checked = state.preferences.biometricLockEnabled,
                            enabled = state.canUseBiometrics,
                            onCheckedChange = viewModel::setBiometricLock
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.prepareBackupExport(encrypted = false) },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Backup, null)
                                Text(" JSON Backup")
                            }
                            OutlinedButton(
                                onClick = { viewModel.prepareBackupExport(encrypted = true) },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Lock, null)
                                Text(" Encrypted")
                            }
                        }

                        OutlinedButton(
                            onClick = { openBackupLauncher.launch(arrayOf("*/*")) },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Restore, null)
                            Text("  Restore Backup (JSON / Encrypted)")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenReports,
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Assessment, null)
                                Text(" PDF / CSV")
                            }
                            OutlinedButton(
                                onClick = onOpenCategories,
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Category, null)
                                Text(" Categories")
                            }
                        }
                    }
                }
            }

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
                        Text("Demo Mode & App Info", style = MaterialTheme.typography.titleMedium)
                        SettingSwitchRow(
                            title = "Sample Demo Portfolio",
                            subtitle = "Explore with clearly labelled [Demo] data without affecting real portfolios",
                            checked = state.preferences.isDemoMode,
                            onCheckedChange = viewModel::toggleDemoMode
                        )
                        Text(
                            text = "Personal Wealth v${BuildConfig.VERSION_NAME} • 100% Offline • Zero Network Permissions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}
