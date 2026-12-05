package dev.arya.investmenttracker.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.arya.investmenttracker.domain.model.AllocationSlice
import dev.arya.investmenttracker.domain.model.AssetType
import dev.arya.investmenttracker.ui.theme.AppIcons
import dev.arya.investmenttracker.ui.theme.ExpressiveMotion
import dev.arya.investmenttracker.ui.theme.LocalSemanticFinanceColors

@Composable
fun AnimatedRupeeText(
    targetAmount: Double,
    style: TextStyle,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null
) {
    val animatable = remember { Animatable(0f) }
    LaunchedEffect(targetAmount) {
        animatable.animateTo(
            targetValue = targetAmount.toFloat(),
            animationSpec = ExpressiveMotion.effectsTween(durationMillis = 520)
        )
    }
    Text(
        text = Formatters.currency(animatable.value.toDouble()),
        style = style,
        fontWeight = fontWeight,
        modifier = modifier
    )
}

@Composable
fun ChangeBadge(
    changeAmount: Double,
    changePercent: Double?,
    modifier: Modifier = Modifier,
    showAmount: Boolean = true
) {
    val semantic = LocalSemanticFinanceColors.current
    val isPositive = changeAmount > 0.004
    val isNegative = changeAmount < -0.004

    val containerColor by animateColorAsState(
        targetValue = when {
            isPositive -> semantic.gainContainer
            isNegative -> semantic.lossContainer
            else -> semantic.neutralContainer
        },
        animationSpec = ExpressiveMotion.effectsTween(),
        label = "badgeContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isPositive -> semantic.onGainContainer
            isNegative -> semantic.onLossContainer
            else -> semantic.neutral
        },
        animationSpec = ExpressiveMotion.effectsTween(),
        label = "badgeContent"
    )

    Surface(
        modifier = modifier.animateContentSize(ExpressiveMotion.spatialSpring()),
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isPositive || isNegative) {
                Icon(
                    imageVector = if (isPositive) AppIcons.TrendingUp else AppIcons.TrendingDown,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
            }
            val label = buildString {
                if (showAmount) {
                    append(Formatters.signedCurrency(changeAmount))
                    if (changePercent != null) {
                        append(" (")
                        append(Formatters.signedPercent(changePercent))
                        append(")")
                    }
                } else {
                    append(Formatters.signedPercent(changePercent))
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun AssetTypeBadge(
    type: AssetType,
    modifier: Modifier = Modifier
) {
    val palette = LocalSemanticFinanceColors.current.chartPalette
    val tint = palette[type.ordinal % palette.size]

    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = type.shortCode,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AllocationBar(
    allocations: List<AllocationSlice>,
    modifier: Modifier = Modifier
) {
    if (allocations.isEmpty()) return
    val palette = LocalSemanticFinanceColors.current.chartPalette

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            allocations.forEach { slice ->
                val animatedWeight by animateFloatAsState(
                    targetValue = (slice.sharePercent.toFloat() / 100f).coerceAtLeast(0.02f),
                    animationSpec = ExpressiveMotion.gentleSpring(),
                    label = "allocWeight_${slice.type.name}"
                )
                val color = palette[slice.type.ordinal % palette.size]
                Box(
                    modifier = Modifier
                        .weight(animatedWeight)
                        .height(14.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            allocations.forEach { slice ->
                val color = palette[slice.type.ordinal % palette.size]
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${slice.type.displayName} ${String.format("%.0f%%", slice.sharePercent)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ExpressiveEmptyState(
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
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    imageVector = AppIcons.TrendingUp,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(16.dp)
                        .size(32.dp)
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
                shape = CircleShape
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(primaryLabel)
            }
            if (secondaryLabel != null && onSecondaryClick != null) {
                OutlinedButton(
                    onClick = onSecondaryClick,
                    shape = CircleShape
                ) {
                    Text(secondaryLabel)
                }
            }
        }
    }
}
