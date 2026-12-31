package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.AchievementBadgeDef
import com.example.data.local.CheckupCategory
import com.example.data.local.CheckupChecklistEntity
import com.example.data.local.CheckupHistoryEntity
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HighOrange
import com.example.ui.theme.LowEmerald
import com.example.ui.theme.MediumAmber
import com.example.ui.theme.ObsidianBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun checkupScoreColor(score: Int): Color = when {
    score >= 80 -> LowEmerald
    score >= 55 -> ElectricBlue
    score >= 35 -> HighOrange
    else -> CriticalRed
}

@Composable
fun CategoryScoreRow(
    category: CheckupCategory,
    score: Int,
    modifier: Modifier = Modifier
) {
    val accent = checkupScoreColor(score)
    val animatedProgress by animateFloatAsState(
        targetValue = (score.coerceIn(0, 100) / 100f),
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "categoryBarProgress"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = category.label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$score%",
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(BorderSubtle.copy(alpha = 0.85f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(CobaltPrimary, accent)
                        )
                    )
            )
        }
    }
}

@Composable
fun CheckupProgressChart(
    historyDescending: List<CheckupHistoryEntity>,
    modifier: Modifier = Modifier
) {
    val ordered = historyDescending.reversed().takeLast(8)
    if (ordered.isEmpty()) return

    val lineColor = ElectricBlue
    val fillStart = CobaltPrimary.copy(alpha = 0.36f)
    val gridColor = BorderSubtle.copy(alpha = 0.7f)
    val dotCenter = ObsidianBg
    val dateFmt = SimpleDateFormat("MMM d", Locale.getDefault())

    LiquidGlassCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Progress Tracking",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${ordered.size} checkup(s) recorded",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (ordered.size >= 2) {
                    val delta = ordered.last().overallScore - ordered[ordered.lastIndex - 1].overallScore
                    val sign = if (delta >= 0) "+" else ""
                    StatusTag(
                        text = "${sign}$delta PTS",
                        accent = if (delta >= 0) LowEmerald else HighOrange
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .testTag("checkup_progress_chart")
            ) {
                val topPad = 10.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                repeat(3) { idx ->
                    val y = topPad + (chartHeight / 2f) * idx
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (ordered.size == 1) {
                    val y = topPad + chartHeight * (1f - (ordered.first().overallScore / 100f))
                    val pt = Offset(size.width / 2f, y)
                    drawCircle(color = lineColor.copy(alpha = 0.25f), radius = 12.dp.toPx(), center = pt)
                    drawCircle(color = lineColor, radius = 5.dp.toPx(), center = pt)
                    drawCircle(color = dotCenter, radius = 2.dp.toPx(), center = pt)
                } else {
                    val stepX = size.width / (ordered.size - 1).toFloat()
                    val coords = ordered.mapIndexed { idx, entry ->
                        val x = idx * stepX
                        val y = topPad + chartHeight * (1f - (entry.overallScore.coerceIn(0, 100) / 100f))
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
                            colors = listOf(fillStart, Color.Transparent),
                            startY = topPad,
                            endY = size.height
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    coords.forEach { pt ->
                        drawCircle(color = lineColor, radius = 4.dp.toPx(), center = pt)
                        drawCircle(color = dotCenter, radius = 1.8.dp.toPx(), center = pt)
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = dateFmt.format(Date(ordered.first().timestampMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Latest: ${ordered.last().overallScore}/100",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricBlue
                )
            }
        }
    }
}

@Composable
fun ChecklistItemCard(
    item: CheckupChecklistEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (item.isCompleted) LowEmerald else ElectricBlue

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("checklist_item_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        borderAccent = accent,
        borderAlphaTop = if (item.isCompleted) 0.45f else 0.22f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Top
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.testTag("checklist_toggle_${item.id}")
            ) {
                Icon(
                    imageVector = if (item.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (item.isCompleted) "Mark incomplete" else "Mark completed",
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onToggle)
                    .padding(top = 8.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.isFromAi) {
                        StatusTag(text = "GEMINI AI", accent = ElectricBlue)
                    }
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (item.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("checklist_delete_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Remove item",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun AchievementBadgeCard(
    badge: AchievementBadgeDef,
    isUnlocked: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (isUnlocked) MediumAmber else MaterialTheme.colorScheme.outline

    LiquidGlassCard(
        modifier = modifier
            .width(156.dp)
            .testTag("badge_${badge.id}"),
        shape = RoundedCornerShape(18.dp),
        borderAccent = if (isUnlocked) MediumAmber else Color.White,
        borderAlphaTop = if (isUnlocked) 0.52f else 0.14f,
        tint = if (isUnlocked) MediumAmber.copy(alpha = 0.12f) else ObsidianBg
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(accent.copy(alpha = if (isUnlocked) 0.2f else 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isUnlocked) Icons.Outlined.EmojiEvents else Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = badge.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isUnlocked) MaterialTheme.colorScheme.onBackground
                else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = badge.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
            StatusTag(
                text = if (isUnlocked) "UNLOCKED" else "LOCKED",
                accent = if (isUnlocked) LowEmerald else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
