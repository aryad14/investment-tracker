package dev.arya.investmenttracker.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.arya.investmenttracker.domain.model.AssetPerformance
import dev.arya.investmenttracker.ui.theme.ExpressiveMotion
import dev.arya.investmenttracker.ui.theme.expressivePressScale

@Composable
fun AssetCard(
    performance: AssetPerformance,
    onClick: () -> Unit,
    onLogTodayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val asset = performance.asset
    val cardInteractionSource = remember { MutableInteractionSource() }

    Card(
        onClick = onClick,
        interactionSource = cardInteractionSource,
        modifier = modifier
            .fillMaxWidth()
            .expressivePressScale(cardInteractionSource)
            .animateContentSize(ExpressiveMotion.spatialSpring()),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AssetTypeBadge(type = asset.type)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = asset.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = buildString {
                        append(asset.type.displayName)
                        if (!asset.symbol.isNullOrBlank()) {
                            append(" • ")
                            append(asset.symbol)
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.currency(performance.currentValue),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Inv. ${Formatters.compactCurrency(performance.effectiveInvestedAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ChangeBadge(
                        changeAmount = performance.totalGain,
                        changePercent = performance.totalGainPercent
                    )
                    val dailyText = if (performance.dailyDelta.baselineValue != null) {
                        "1D: ${Formatters.signedCurrency(performance.dailyDelta.changeAmount)} (${Formatters.signedPercent(performance.dailyDelta.changePercent)})"
                    } else {
                        performance.lastUpdated?.let { "Logged ${Formatters.shortDate(it)}" } ?: "No daily logs yet"
                    }
                    Text(
                        text = dailyText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalButton(
                    onClick = onLogTodayClick,
                    shape = CircleShape
                ) {
                    Text(
                        text = "Log Value",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
