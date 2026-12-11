package com.example.ui.components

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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.ProgressBucket
import com.example.ui.theme.CyclingBlue
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SportOutline
import com.example.ui.theme.SportSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.Formatters

@Composable
fun ProgressStackedBarChart(
    buckets: List<ProgressBucket>,
    modifier: Modifier = Modifier
) {
    if (buckets.isEmpty() || buckets.all { it.totalKm <= 0.001 }) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SportSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Belum ada jarak tercatat pada periode ini.\nMulai sesi lari atau bersepeda untuk melihat grafik.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    val maxKm = buckets.maxOf { it.totalKm }.coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LegendDot(color = EmeraldPrimary, label = "Lari")
            LegendDot(color = CyclingBlue, label = "Bersepeda")
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Maks ${Formatters.formatKmValue(maxKm)} km",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val chartHeight = size.height - 16.dp.toPx()
                val slotWidth = size.width / buckets.size.coerceAtLeast(1)
                val barWidth = (slotWidth * 0.48f).coerceAtMost(28.dp.toPx())

                // Subtle horizontal guide lines
                for (i in 0..3) {
                    val y = chartHeight * (i / 3f)
                    drawLine(
                        color = SportOutline,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                buckets.forEachIndexed { index, bucket ->
                    val x = index * slotWidth + (slotWidth - barWidth) / 2f
                    val totalHeight = ((bucket.totalKm / maxKm) * chartHeight).toFloat()
                    val runHeight = ((bucket.runDistanceKm / maxKm) * chartHeight).toFloat()
                    val cycleHeight = ((bucket.cycleDistanceKm / maxKm) * chartHeight).toFloat()

                    // Track background pill
                    drawRoundRect(
                        color = SportSurfaceVariant,
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, chartHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )

                    if (totalHeight > 1f) {
                        var currentBottom = chartHeight
                        if (runHeight > 0.5f) {
                            drawRoundRect(
                                color = EmeraldPrimary,
                                topLeft = Offset(x, currentBottom - runHeight),
                                size = Size(barWidth, runHeight),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                            currentBottom -= runHeight
                        }
                        if (cycleHeight > 0.5f) {
                            drawRoundRect(
                                color = CyclingBlue,
                                topLeft = Offset(x, currentBottom - cycleHeight),
                                size = Size(barWidth, cycleHeight),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            buckets.forEach { bucket ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (bucket.totalKm > 0.0) Formatters.formatKmValue(bucket.totalKm) else "-",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    }
}

@Composable
fun MetricLineChart(
    values: List<Float>,
    lineColor: Color,
    emptyText: String,
    valueFormatter: (Float) -> String,
    invertY: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (values.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SportSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    val minVal = values.minOrNull() ?: 0f
    val maxVal = values.maxOrNull() ?: 1f
    val avgVal = values.average().toFloat()
    val range = (maxVal - minVal).takeIf { it > 0.001f } ?: 1f

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Min: ${valueFormatter(minVal)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Text(
                text = "Rata-rata: ${valueFormatter(avgVal)}",
                style = MaterialTheme.typography.labelSmall,
                color = lineColor,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Maks: ${valueFormatter(maxVal)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SportSurfaceVariant.copy(alpha = 0.55f))
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            val w = size.width
            val h = size.height

            for (i in 0..2) {
                val gy = h * (i / 2f)
                drawLine(
                    color = SportOutline,
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val linePath = Path()
            val fillPath = Path()

            values.forEachIndexed { idx, v ->
                val x = (idx.toFloat() / (values.size - 1).coerceAtLeast(1)) * w
                val norm = ((v - minVal) / range).coerceIn(0f, 1f)
                val y = if (invertY) {
                    norm * h
                } else {
                    h - (norm * h)
                }

                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                if (idx == values.lastIndex) {
                    fillPath.lineTo(x, h)
                    fillPath.close()
                }
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f))
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}
