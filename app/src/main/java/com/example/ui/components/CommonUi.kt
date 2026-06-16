package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SafeGreen
import com.example.ui.theme.AlertOrange
import com.example.ui.theme.DangerRed

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
fun MetricCard(
    label: String,
    value: String,
    statusColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.padding(4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 4.dp)
                    .background(statusColor, RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
fun StatusChip(
    status: String,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor) = when (status.uppercase()) {
        "SAFE" -> Pair(SafeGreen.copy(alpha = 0.15f), SafeGreen)
        "MODERATE", "MEDIUM", "LOW" -> Pair(AlertOrange.copy(alpha = 0.15f), AlertOrange)
        "DANGER", "HIGH", "CRITICAL" -> Pair(DangerRed.copy(alpha = 0.15f), DangerRed)
        else -> Pair(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
    }

    Box(
        modifier = modifier
            .background(bgColor, RoundedCornerShape(24.dp))
            .border(1.dp, textColor.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = status,
            color = textColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun LiveSymptomTrendChart(
    points: List<Float>,
    days: List<String>,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 1000)
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Community Waterborne Exposure Signals (Last 7 Days)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                if (points.isEmpty()) return@Canvas

                val width = size.width
                val height = size.height
                val maxPoint = points.maxOrNull() ?: 10f
                val minPoint = 0f
                val range = maxPoint - minPoint
                val stepX = width / (points.size - 1)

                val drawPoints = points.mapIndexed { index, point ->
                    val x = index * stepX
                    val y = height - ((point - minPoint) / range * height * 0.8f) - (height * 0.1f)
                    Offset(x, y)
                }

                // Draw background gradient grid lines
                val gridLines = 4
                for (i in 0..gridLines) {
                    val yGrid = height * 0.1f + (height * 0.8f) * i / gridLines
                    drawLine(
                        color = lineColor.copy(alpha = 0.1f),
                        start = Offset(0f, yGrid),
                        end = Offset(width, yGrid),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val strokePath = Path().apply {
                    val first = drawPoints.first()
                    moveTo(first.x, first.y)
                    for (i in 1 until drawPoints.size) {
                        val to = drawPoints[i]
                        val prev = drawPoints[i - 1]
                        val controlX = (prev.x + to.x) / 2
                        cubicTo(controlX, prev.y, controlX, to.y, to.x, to.y)
                    }
                }

                // Smoothly draw the line
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx())
                )

                // Fill translucent background below path
                val areaPath = Path().apply {
                    addPath(strokePath)
                    lineTo(drawPoints.last().x, height)
                    lineTo(drawPoints.first().x, height)
                    close()
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.3f), Color.Transparent)
                    )
                )

                // Draw active circles
                drawPoints.forEachIndexed { i, offset ->
                    drawCircle(
                        color = lineColor,
                        radius = 4.dp.toPx(),
                        center = offset
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.dp.toPx(),
                        center = offset
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                days.forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
