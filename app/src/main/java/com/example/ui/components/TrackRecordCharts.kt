package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberMilestone
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SapphireSecondary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.DayPerformancePoint

@Composable
fun ProductivityScoreRing(
    scorePercent: Int,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (scorePercent.coerceIn(0, 100)) / 100f,
        animationSpec = tween(durationMillis = 700),
        label = "scoreRing"
    )
    Box(
        modifier = modifier.size(88.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = CharcoalBorder,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(SapphireSecondary, EmeraldPrimary, EmeraldPrimary)
                ),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$scorePercent%",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "SCORE",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldPrimary
            )
        }
    }
}

@Composable
fun WeeklyTrendChart(
    points: List<DayPerformancePoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            val chartHeight = size.height - 16.dp.toPx()
            val count = points.size
            val slotWidth = size.width / count.toFloat()
            val barWidth = (slotWidth * 0.42f).coerceAtMost(24.dp.toPx())

            // Subtle horizontal grid lines
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val y = chartHeight * (1f - frac) + 8.dp.toPx()
                drawLine(
                    color = CharcoalBorder.copy(alpha = 0.55f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val linePath = Path()
            points.forEachIndexed { index, pt ->
                val centerX = slotWidth * index + slotWidth / 2f
                val normalized = (pt.scorePercent.coerceIn(0, 100)) / 100f
                val barHeight = (chartHeight * normalized).coerceAtLeast(4.dp.toPx())
                val topY = chartHeight - barHeight + 8.dp.toPx()

                // Bar
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(EmeraldPrimary.copy(alpha = 0.85f), SapphireSecondary.copy(alpha = 0.45f))
                    ),
                    topLeft = Offset(centerX - barWidth / 2f, topY),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                if (index == 0) linePath.moveTo(centerX, topY) else linePath.lineTo(centerX, topY)
            }

            // Smooth overlay trend line
            drawPath(
                path = linePath,
                color = TextPrimary.copy(alpha = 0.85f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
            points.forEachIndexed { index, pt ->
                val centerX = slotWidth * index + slotWidth / 2f
                val normalized = (pt.scorePercent.coerceIn(0, 100)) / 100f
                val barHeight = (chartHeight * normalized).coerceAtLeast(4.dp.toPx())
                val topY = chartHeight - barHeight + 8.dp.toPx()
                drawCircle(
                    color = EmeraldPrimary,
                    radius = 4.dp.toPx(),
                    center = Offset(centerX, topY)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(pt.label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("${pt.scorePercent}%", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                }
            }
        }
    }
}

@Composable
fun CategoryBreakdownChart(
    categoryTotals: Map<String, Int>,
    modifier: Modifier = Modifier
) {
    val palette = listOf(
        EmeraldPrimary,
        SapphireSecondary,
        AmberMilestone,
        Color(0xFF8B5CF6),
        Color(0xFF06B6D4),
        CoralAlert,
        Color(0xFFEC4899)
    )
    val entries = categoryTotals.entries.sortedByDescending { it.value }
    val total = entries.sumOf { it.value }.coerceAtLeast(1)

    if (entries.isEmpty()) {
        Text(
            text = "Log activities to visualize category distribution.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(110.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 16.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                var startAngle = -90f
                entries.forEachIndexed { idx, (_, count) ->
                    val sweep = (count.toFloat() / total.toFloat()) * 360f
                    drawArc(
                        color = palette[idx % palette.size],
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$total", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text("TOTAL", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            entries.take(5).forEachIndexed { idx, (cat, count) ->
                val color = palette[idx % palette.size]
                val pct = (count * 100) / total
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = cat,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$count ($pct%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(CharcoalElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(pct / 100f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(color)
                    )
                }
            }
        }
    }
}
