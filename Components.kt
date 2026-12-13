package com.example.wifihelper.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

val GoodGreen = Color(0xFF2E9E5B)
val WarnYellow = Color(0xFFE0A100)
val WarnOrange = Color(0xFFE8710A)
val BadRed = Color(0xFFD93025)

fun signalColor(percent: Int): Color = when {
    percent >= 70 -> GoodGreen
    percent >= 45 -> WarnYellow
    percent >= 25 -> WarnOrange
    else -> BadRed
}

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            content()
        }
    }
}

@Composable
fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun SignalGauge(
    percent: Int,
    caption: String,
    modifier: Modifier = Modifier,
) {
    val color = signalColor(percent)
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier = modifier.size(210.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 18.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(
                color = track,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            drawArc(
                color = color,
                startAngle = 150f,
                sweepAngle = 240f * percent / 100f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun LatencyChart(
    series: List<Double?>,
    planned: Int,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    val lossColor = MaterialTheme.colorScheme.error
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp),
    ) {
        val n = max(planned, series.size)
        val top = 8.dp.toPx()
        val bottom = size.height - 8.dp.toPx()
        val maxValue = max(50.0, (series.filterNotNull().maxOrNull() ?: 0.0) * 1.2)

        drawLine(gridColor, Offset(0f, bottom), Offset(size.width, bottom), 2f)
        drawLine(gridColor, Offset(0f, top), Offset(size.width, top), 2f)

        var previous: Offset? = null
        series.forEachIndexed { index, value ->
            val x = if (n > 1) size.width * index / (n - 1) else size.width / 2f
            if (value == null) {
                drawLine(lossColor, Offset(x, bottom - 16.dp.toPx()), Offset(x, bottom), 5f)
                previous = null
            } else {
                val y = bottom - (value / maxValue).toFloat() * (bottom - top)
                val point = Offset(x, y)
                previous?.let { drawLine(lineColor, it, point, 4f) }
                drawCircle(lineColor, 5f, point)
                previous = point
            }
        }
    }
}

data class Bar(
    val label: String,
    val value: Float,
    val count: Int,
    val highlight: Boolean,
)

@Composable
fun BarChart(
    bars: List<Bar>,
    modifier: Modifier = Modifier,
    barWidth: Dp = 22.dp,
) {
    if (bars.isEmpty()) return
    val maxValue = max(0.5f, bars.maxOf { it.value })
    val normal = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .height(150.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        bars.forEach { bar ->
            Column(
                modifier = Modifier.width(barWidth),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                if (bar.count > 0) {
                    Text(text = "${bar.count}", fontSize = 10.sp)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((100f * bar.value / maxValue).coerceAtLeast(2f).dp)
                        .background(
                            color = if (bar.highlight) GoodGreen else normal,
                            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                        ),
                )
                Text(text = bar.label, fontSize = 10.sp)
            }
        }
    }
}
