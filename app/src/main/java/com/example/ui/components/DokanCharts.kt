package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ChartPoint
import com.example.ui.theme.LocalDokanColors
import com.example.util.BengaliFormat
import kotlin.math.abs

@Composable
fun BengaliBarChart(
    points: List<ChartPoint>,
    barColor: Color = MaterialTheme.colorScheme.primary,
    negativeBarColor: Color = LocalDokanColors.current.due,
    emptyText: String = "এখনও কোনো লেনদেনের তথ্য নেই",
    modifier: Modifier = Modifier
) {
    if (points.isEmpty() || points.all { it.valuePoisha == 0L }) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(emptyText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val maxAbs = maxOf(100L, points.maxOf { abs(it.valuePoisha) })
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "সর্বোচ্চ: ${BengaliFormat.formatCompactTaka(maxAbs)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val total = points.sumOf { it.valuePoisha }
            Text(
                text = "মোট: ${BengaliFormat.formatTaka(total)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            val w = size.width
            val h = size.height
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            // 3 horizontal guide lines
            for (i in 0..2) {
                val y = h * (i / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (i < 2) dash else null
                )
            }

            val slotWidth = w / points.size.toFloat()
            val barWidth = (slotWidth * 0.56f).coerceAtMost(32.dp.toPx())
            points.forEachIndexed { idx, pt ->
                val ratio = (abs(pt.valuePoisha).toFloat() / maxAbs.toFloat()).coerceIn(0f, 1f)
                val barH = maxOf(if (pt.valuePoisha != 0L) 6.dp.toPx() else 0f, ratio * (h - 8.dp.toPx()))
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                val y = h - barH
                drawRoundRect(
                    color = if (pt.valuePoisha < 0L) negativeBarColor else barColor,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun ExpenseDonutChart(
    items: List<ChartPoint>,
    modifier: Modifier = Modifier
) {
    val dokanColors = LocalDokanColors.current
    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        dokanColors.brass,
        dokanColors.due,
        dokanColors.profit,
        dokanColors.cash,
        MaterialTheme.colorScheme.secondary
    )
    val positive = items.filter { it.valuePoisha > 0L }
    if (positive.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(120.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "এই মাসে এখনও কোনো খরচ যুক্ত হয়নি",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    val total = positive.sumOf { it.valuePoisha }.coerceAtLeast(1L)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(modifier = Modifier.size(124.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                val stroke = 20.dp.toPx()
                var startAngle = -90f
                positive.forEachIndexed { idx, item ->
                    val sweep = (item.valuePoisha.toFloat() / total.toFloat()) * 360f
                    drawArc(
                        color = palette[idx % palette.size],
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("মোট খরচ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    BengaliFormat.formatCompactTaka(total),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            positive.take(5).forEachIndexed { idx, item ->
                val pct = ((item.valuePoisha * 100L) / total).toInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(palette[idx % palette.size])
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${BengaliFormat.formatTaka(item.valuePoisha)} (${BengaliFormat.toBengaliDigits(pct.toString())}%)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
