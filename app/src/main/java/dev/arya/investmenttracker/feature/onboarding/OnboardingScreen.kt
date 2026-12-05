package dev.arya.investmenttracker.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.arya.investmenttracker.core.designsystem.LocalAppHaptics

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val haptics = LocalAppHaptics.current
    var portfolioName by remember { mutableStateOf("Personal Portfolio") }
    var portfolioDescription by remember { mutableStateOf("") }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp)
                    )
                    Column {
                        Text(
                            text = "Personal Wealth",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Private Investment Command Center",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Text(
                text = "Your financial data, strictly yours.",
                style = MaterialTheme.typography.headlineSmall
            )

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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PrincipleRow(
                        icon = Icons.Rounded.Lock,
                        title = "Stays 100% on your device",
                        subtitle = "No accounts, no login, no telemetry or cloud sync."
                    )
                    PrincipleRow(
                        icon = Icons.Rounded.VerifiedUser,
                        title = "No broker or bank connections",
                        subtitle = "Never asks for credentials or external account linking."
                    )
                    PrincipleRow(
                        icon = Icons.Rounded.EditNote,
                        title = "Manual tracking, real analytics",
                        subtitle = "Record valuations, daily P&L, and transactions manually to compute XIRR, CAGR & cost basis."
                    )
                    PrincipleRow(
                        icon = Icons.Rounded.CloudOff,
                        title = "Works completely offline",
                        subtitle = "All calculations and charts run locally on-device."
                    )
                    PrincipleRow(
                        icon = Icons.Rounded.Backup,
                        title = "You control your backups",
                        subtitle = "Export JSON, encrypted backups, PDF, and CSV reports anytime."
                    )
                }
            }

            Text(
                text = "Create your first portfolio",
                style = MaterialTheme.typography.titleMedium
            )

            OutlinedTextField(
                value = portfolioName,
                onValueChange = { portfolioName = it },
                label = { Text("Portfolio Name") },
                placeholder = { Text("e.g. Personal Portfolio, Long-Term") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = portfolioDescription,
                onValueChange = { portfolioDescription = it },
                label = { Text("Description (Optional)") },
                placeholder = { Text("e.g. Core Indian equity & debt holdings") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    haptics.confirm()
                    viewModel.createFirstPortfolio(portfolioName, portfolioDescription)
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Start Tracking")
            }

            OutlinedButton(
                onClick = {
                    haptics.confirm()
                    viewModel.startWithDemoPortfolio()
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Explore with Demo Portfolio (Sample)")
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PrincipleRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier
                    .padding(8.dp)
                    .size(18.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
