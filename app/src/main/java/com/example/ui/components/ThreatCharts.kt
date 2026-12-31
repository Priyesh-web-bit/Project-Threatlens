package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.ThreatTelemetry
import com.example.data.local.VelocityPoint
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HighOrange
import com.example.ui.theme.LowEmerald
import com.example.ui.theme.MediumAmber
import com.example.ui.viewmodel.CveFilter
import kotlin.math.abs

@Composable
fun ThreatIndexGauge(
    score: Int,
    postureLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 108.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (score.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "gaugeProgress"
    )
    val gaugeAccent = when {
        score >= 80 -> CriticalRed
        score >= 55 -> HighOrange
        else -> ElectricBlue
    }
    val trackColor = BorderSubtle.copy(alpha = 0.85f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 10.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Background track
            drawArc(
                color = trackColor,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            // Soft outer glow arc
            drawArc(
                color = gaugeAccent.copy(alpha = 0.22f),
                startAngle = 140f,
                sweepAngle = 260f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx + 6.dp.toPx(), cap = StrokeCap.Round)
            )
            // Active sweep arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(CobaltPrimary, ElectricBlue, gaugeAccent)
                ),
                startAngle = 140f,
                sweepAngle = 260f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (score > 0) score.toString() else "--",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = postureLabel,
                style = MaterialTheme.typography.labelSmall,
                color = gaugeAccent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ThreatVelocityChart(
    points: List<VelocityPoint>,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    val selected = points.getOrElse(selectedIndex) { points.last() }

    val lineColor = ElectricBlue
    val fillStart = CobaltPrimary.copy(alpha = 0.42f)
    val fillEnd = Color.Transparent
    val gridColor = BorderSubtle.copy(alpha = 0.7f)
    val markerBg = MaterialTheme.colorScheme.background

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Advisory & KEV Velocity",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap graph to inspect daily disclosure count",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "${selected.count} CVEs",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = selected.dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .testTag("velocity_chart")
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (points.size > 1) {
                                val stepX = size.width / (points.size - 1).toFloat()
                                val closest = points.indices.minByOrNull { idx ->
                                    abs(offset.x - idx * stepX)
                                } ?: points.lastIndex
                                selectedIndex = closest
                            }
                        }
                    }
            ) {
                val topPad = 14.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val maxCount = (points.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
                val stepX = size.width / (points.size - 1).toFloat()

                // Horizontal guide lines
                repeat(3) { i ->
                    val y = topPad + (chartHeight / 2f) * i
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val coords = points.mapIndexed { idx, pt ->
                    val x = idx * stepX
                    val y = topPad + chartHeight * (1f - (pt.count.toFloat() / maxCount.toFloat()))
                    Offset(x, y)
                }

                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.lastIndex) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }

                val areaPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, size.height)
                    lineTo(coords.first().x, size.height)
                    close()
                }

                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(fillStart, fillEnd),
                        startY = topPad,
                        endY = size.height
                    )
                )

                // Subtle glow stroke underneath
                drawPath(
                    path = linePath,
                    color = lineColor.copy(alpha = 0.25f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Vertical cursor at selected point
                val activeCoord = coords.getOrElse(selectedIndex) { coords.last() }
                drawLine(
                    color = ElectricBlue.copy(alpha = 0.45f),
                    start = Offset(activeCoord.x, topPad),
                    end = Offset(activeCoord.x, size.height),
                    strokeWidth = 1.dp.toPx()
                )

                coords.forEachIndexed { idx, pt ->
                    val isSelected = idx == selectedIndex
                    if (isSelected) {
                        drawCircle(
                            color = ElectricBlue.copy(alpha = 0.28f),
                            radius = 10.dp.toPx(),
                            center = pt
                        )
                    }
                    drawCircle(
                        color = if (isSelected) ElectricBlue else CobaltPrimary,
                        radius = if (isSelected) 5.dp.toPx() else 3.2.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = markerBg,
                        radius = if (isSelected) 2.2.dp.toPx() else 1.2.dp.toPx(),
                        center = pt
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = points.first().dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = points[points.size / 2].dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = points.last().dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SeverityDistributionChart(
    telemetry: ThreatTelemetry,
    onSegmentTap: (CveFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val total = (telemetry.criticalCount + telemetry.highCount + telemetry.mediumCount + telemetry.lowCount)
        .coerceAtLeast(1)

    val segments = listOf(
        Triple("Critical", telemetry.criticalCount, CriticalRed to CveFilter.CRITICAL),
        Triple("High", telemetry.highCount, HighOrange to CveFilter.HIGH),
        Triple("Medium", telemetry.mediumCount, MediumAmber to CveFilter.MEDIUM),
        Triple("Low", telemetry.lowCount, LowEmerald to CveFilter.ALL)
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Severity Distribution",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap a severity tier to jump directly to matching CVEs",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Segmented horizontal distribution bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(BorderSubtle),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                segments.forEach { (_, count, pair) ->
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .weight(count.toFloat() / total.toFloat())
                                .fillMaxSize()
                                .background(pair.first)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                segments.forEach { (label, count, pair) ->
                    val color = pair.first
                    val targetFilter = pair.second
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSegmentTap(targetFilter) }
                            .testTag("severity_segment_${label.lowercase()}"),
                        color = color.copy(alpha = 0.09f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, color.copy(alpha = 0.28f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(color, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                color = color,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
