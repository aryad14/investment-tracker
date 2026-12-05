package dev.arya.investmenttracker.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import dev.arya.investmenttracker.domain.model.ValuationPoint

@Composable
fun TrendLineChart(
    historyPoints: List<ValuationPoint>,
    projectedPoints: List<ValuationPoint> = emptyList(),
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    projectionColor: Color = MaterialTheme.colorScheme.tertiary
) {
    val allPoints = historyPoints + projectedPoints.drop(if (historyPoints.isNotEmpty()) 1 else 0)
    if (allPoints.isEmpty()) return

    val minVal = allPoints.minOf { it.value }
    val maxVal = allPoints.maxOf { it.value }
    val range = (maxVal - minVal).takeIf { it > 0.0 } ?: (maxVal * 0.1).coerceAtLeast(1.0)
    val paddedMin = minVal - range * 0.08
    val paddedMax = maxVal + range * 0.08
    val paddedRange = (paddedMax - paddedMin).coerceAtLeast(1.0)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    val revealProgress = remember { Animatable(0f) }
    LaunchedEffect(allPoints) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "chartPulse")
    val pulseRadius by infiniteTransition.animateFloat(
        initialValue = 8f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseRadius"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "High: ${Formatters.compactCurrency(maxVal)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Low: ${Formatters.compactCurrency(minVal)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
        ) {
            val width = size.width
            val height = size.height
            val horizontalPad = 12f
            val verticalPad = 12f
            val usableWidth = (width - horizontalPad * 2).coerceAtLeast(1f)
            val usableHeight = (height - verticalPad * 2).coerceAtLeast(1f)

            // Subtle horizontal reference lines
            listOf(0.25f, 0.5f, 0.75f).forEach { fraction ->
                val y = verticalPad + usableHeight * fraction
                drawLine(
                    color = gridColor,
                    start = Offset(horizontalPad, y),
                    end = Offset(width - horizontalPad, y),
                    strokeWidth = 1.5f
                )
            }

            val totalCount = allPoints.size
            fun pointOffset(index: Int, value: Double): Offset {
                val x = if (totalCount <= 1) {
                    width / 2f
                } else {
                    horizontalPad + (index.toFloat() / (totalCount - 1)) * usableWidth
                }
                val normalizedY = ((value - paddedMin) / paddedRange).toFloat()
                val y = verticalPad + usableHeight * (1f - normalizedY)
                return Offset(x, y)
            }

            val historyCount = historyPoints.size
            clipRect(right = width * revealProgress.value) {
                if (historyCount >= 1) {
                val historyOffsets = historyPoints.mapIndexed { idx, pt ->
                    pointOffset(idx, pt.value)
                }

                if (historyOffsets.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(historyOffsets.first().x, historyOffsets.first().y)
                        for (i in 1 until historyOffsets.size) {
                            val prev = historyOffsets[i - 1]
                            val curr = historyOffsets[i]
                            val midX = (prev.x + curr.x) / 2f
                            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(historyOffsets.last().x, height - verticalPad)
                        lineTo(historyOffsets.first().x, height - verticalPad)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.26f),
                                lineColor.copy(alpha = 0.0f)
                            )
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 6f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                historyOffsets.forEach { offset ->
                    drawCircle(
                        color = lineColor,
                        radius = 5.5f,
                        center = offset
                    )
                }
            }

            if (projectedPoints.size >= 2) {
                val startIndex = (historyCount - 1).coerceAtLeast(0)
                val projOffsets = projectedPoints.mapIndexed { idx, pt ->
                    pointOffset(startIndex + idx, pt.value)
                }
                val projPath = Path().apply {
                    moveTo(projOffsets.first().x, projOffsets.first().y)
                    for (i in 1 until projOffsets.size) {
                        val prev = projOffsets[i - 1]
                        val curr = projOffsets[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                drawPath(
                    path = projPath,
                    color = projectionColor,
                    style = Stroke(
                        width = 5f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )
                )
                drawCircle(
                    color = projectionColor.copy(alpha = 0.25f),
                    radius = pulseRadius,
                    center = projOffsets.last()
                )
                drawCircle(
                    color = projectionColor,
                    radius = 7f,
                    center = projOffsets.last()
                )
            }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = Formatters.shortDate(allPoints.first().date),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = Formatters.shortDate(allPoints.last().date),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
