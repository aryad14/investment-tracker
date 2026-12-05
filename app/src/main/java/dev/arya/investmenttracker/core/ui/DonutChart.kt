package dev.arya.investmenttracker.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.arya.investmenttracker.core.common.CurrencyFormatter
import dev.arya.investmenttracker.core.designsystem.ExpressiveMotion
import dev.arya.investmenttracker.core.designsystem.LocalReducedMotion
import dev.arya.investmenttracker.domain.model.AllocationItem

@Composable
fun AllocationDonutChart(
    allocations: List<AllocationItem>,
    modifier: Modifier = Modifier,
    compactCurrency: Boolean = false
) {
    if (allocations.isEmpty()) return

    var selectedIndex by remember(allocations) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, allocations.lastIndex)
    val selected = allocations[safeIndex]

    val reducedMotion = LocalReducedMotion.current
    val sweepAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(allocations, reducedMotion) {
        if (reducedMotion) {
            sweepAnim.snapTo(1f)
        } else {
            sweepAnim.snapTo(0f)
            sweepAnim.animateTo(1f, ExpressiveMotion.metricTween(durationMs = 520))
        }
    }

    val accessibilitySummary = allocations.joinToString(", ") {
        "${it.category.name} ${it.allocationPercent.toPlainString()}%"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Asset allocation: $accessibilitySummary" },
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier.size(152.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(144.dp)) {
                    val strokeWidth = 24.dp.toPx()
                    val selectedStrokeWidth = 28.dp.toPx()
                    val diameter = size.minDimension - selectedStrokeWidth
                    val topLeft = Offset(
                        (size.width - diameter) / 2f,
                        (size.height - diameter) / 2f
                    )
                    val arcSize = Size(diameter, diameter)

                    var startAngle = -90f
                    val gap = if (allocations.size > 1) 2.5f else 0f

                    allocations.forEachIndexed { idx, item ->
                        val fraction = (item.allocationPercent.toFloat() / 100f).coerceIn(0.01f, 1f)
                        val fullSweep = (360f * fraction - gap).coerceAtLeast(2f)
                        val sweep = fullSweep * sweepAnim.value
                        val color = Color(item.category.colorHex)
                        val isSelected = idx == safeIndex

                        drawArc(
                            color = if (isSelected) color else color.copy(alpha = 0.78f),
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(
                                width = if (isSelected) selectedStrokeWidth else strokeWidth,
                                cap = StrokeCap.Round
                            )
                        )
                        startAngle += 360f * fraction
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${selected.allocationPercent.toPlainString()}%",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = selected.category.code,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allocations.forEachIndexed { idx, item ->
                    val isSelected = idx == safeIndex
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { selectedIndex = idx },
                        shape = MaterialTheme.shapes.small,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            Color.Transparent
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(item.category.colorHex))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.category.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.investmentCount} holding(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${item.allocationPercent.toPlainString()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (compactCurrency) {
                                        CurrencyFormatter.formatCompactPaise(item.currentValuePaise)
                                    } else {
                                        CurrencyFormatter.formatPaise(item.currentValuePaise, showDecimals = false)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
