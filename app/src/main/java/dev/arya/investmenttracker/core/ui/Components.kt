package dev.arya.investmenttracker.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.arya.investmenttracker.core.common.CurrencyFormatter
import dev.arya.investmenttracker.core.designsystem.ExpressiveMotion
import dev.arya.investmenttracker.core.designsystem.LocalReducedMotion
import dev.arya.investmenttracker.core.designsystem.LocalSemanticFinanceColors
import dev.arya.investmenttracker.core.designsystem.pressableScale
import dev.arya.investmenttracker.domain.model.InvestmentCategory
import dev.arya.investmenttracker.domain.model.MetricValue
import java.math.BigDecimal
import kotlin.math.roundToLong

@Composable
fun AnimatedRupeeAmount(
    paise: Long,
    style: TextStyle,
    modifier: Modifier = Modifier,
    signed: Boolean = false,
    compact: Boolean = false,
    showDecimals: Boolean = true,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null
) {
    val reducedMotion = LocalReducedMotion.current
    val animatable = remember { Animatable(paise.toFloat()) }

    LaunchedEffect(paise, reducedMotion) {
        if (reducedMotion) {
            animatable.snapTo(paise.toFloat())
        } else {
            animatable.animateTo(
                targetValue = paise.toFloat(),
                animationSpec = ExpressiveMotion.metricTween(reducedMotion = false, durationMs = 360)
            )
        }
    }

    val displayPaise = if (animatable.isRunning) animatable.value.roundToLong() else paise
    val text = when {
        signed && compact -> CurrencyFormatter.formatSignedCompactPaise(displayPaise)
        signed -> CurrencyFormatter.formatSignedPaise(displayPaise, showDecimals)
        compact -> CurrencyFormatter.formatCompactPaise(displayPaise)
        else -> CurrencyFormatter.formatPaise(displayPaise, showDecimals)
    }

    Text(
        text = text,
        style = style,
        color = color,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun PnlStatusPill(
    pnlPaise: Long,
    percent: MetricValue<BigDecimal>? = null,
    modifier: Modifier = Modifier,
    compactAmount: Boolean = false,
    showDecimals: Boolean = true
) {
    val semantic = LocalSemanticFinanceColors.current
    val reducedMotion = LocalReducedMotion.current
    val isGain = pnlPaise > 0L
    val isLoss = pnlPaise < 0L

    val containerColor by animateColorAsState(
        targetValue = when {
            isGain -> semantic.gainContainer
            isLoss -> semantic.lossContainer
            else -> semantic.neutralContainer
        },
        animationSpec = ExpressiveMotion.metricTween(reducedMotion),
        label = "pnlContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isGain -> semantic.onGainContainer
            isLoss -> semantic.onLossContainer
            else -> semantic.neutral
        },
        animationSpec = ExpressiveMotion.metricTween(reducedMotion),
        label = "pnlContent"
    )

    val amountStr = if (compactAmount) {
        CurrencyFormatter.formatSignedCompactPaise(pnlPaise)
    } else {
        CurrencyFormatter.formatSignedPaise(pnlPaise, showDecimals)
    }
    val pctStr = when (percent) {
        is MetricValue.Available -> " (${CurrencyFormatter.formatPercent(percent.value)})"
        else -> ""
    }
    val semanticDesc = when {
        isGain -> "Profit of $amountStr$pctStr"
        isLoss -> "Loss of $amountStr$pctStr"
        else -> "Neutral $amountStr$pctStr"
    }

    Surface(
        modifier = modifier
            .animateContentSize(ExpressiveMotion.cardSpring(reducedMotion))
            .semantics { contentDescription = semanticDesc },
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = when {
                    isGain -> Icons.AutoMirrored.Rounded.TrendingUp
                    isLoss -> Icons.AutoMirrored.Rounded.TrendingDown
                    else -> Icons.Rounded.Remove
                },
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "$amountStr$pctStr",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CategoryAvatar(
    category: InvestmentCategory,
    modifier: Modifier = Modifier
) {
    val tint = Color(category.colorHex)
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = category.code.take(4),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

@Composable
fun ExpressiveSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    infoTooltip: String? = null,
    trailingActionLabel: String? = null,
    onTrailingClick: (() -> Unit)? = null
) {
    var showInfo by remember { mutableStateOf(false) }

    if (showInfo && infoTooltip != null) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text(title) },
            text = { Text(infoTooltip) },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text("Got it") }
            }
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge
                )
                if (infoTooltip != null) {
                    IconButton(
                        onClick = { showInfo = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Explain $title",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailingActionLabel != null && onTrailingClick != null) {
            TextButton(onClick = onTrailingClick) {
                Text(trailingActionLabel)
            }
        }
    }
}

@Composable
fun MetricStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    infoTooltip: String? = null,
    onClick: (() -> Unit)? = null
) {
    var showTooltip by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    if (showTooltip && infoTooltip != null) {
        AlertDialog(
            onDismissRequest = { showTooltip = false },
            title = { Text(label) },
            text = { Text(infoTooltip) },
            confirmButton = {
                TextButton(onClick = { showTooltip = false }) { Text("Close") }
            }
        )
    }

    Card(
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier
                        .pressableScale(interactionSource)
                        .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (infoTooltip != null) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "About $label",
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { showTooltip = true },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!supportingText.isNullOrBlank()) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ExpressiveEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(16.dp)
                        .size(30.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onPrimaryClick,
                shape = CircleShape,
                modifier = Modifier.height(48.dp)
            ) {
                Text(primaryLabel)
            }
            if (secondaryLabel != null && onSecondaryClick != null) {
                OutlinedButton(
                    onClick = onSecondaryClick,
                    shape = CircleShape,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(secondaryLabel)
                }
            }
        }
    }
}

@Composable
fun ConfirmDestructiveDialog(
    title: String,
    message: String,
    confirmLabel: String = "Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
