package com.therealjidenna.robe

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DecimalFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StatsScreen() {
    val ctx = LocalContext.current
    val v = Store.version.intValue
    val days = remember(v) { (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) } }
    val all = remember(v) { Store.transactions(ctx) }
    val byDay = remember(v) { all.groupBy { dayKey(it.time) } }

    val sentPerDay = days.map { d ->
        byDay[d.toString()].orEmpty().filter { !it.incoming }.sumOf { it.amount }
    }
    val receivedPerDay = days.map { d ->
        byDay[d.toString()].orEmpty().filter { it.incoming }.sumOf { it.amount }
    }
    val waterPerDay = remember(v) { days.map { Store.waterOn(ctx, it.toString()) } }
    val target = remember(v) { Store.waterTarget(ctx) }
    val labels = days.map { it.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }

    val monthKey = YearMonth.now().toString()
    val monthTx = all.filter { dayKey(it.time).startsWith(monthKey) }
    val monthSent = monthTx.filter { !it.incoming }.sumOf { it.amount }
    val monthReceived = monthTx.filter { it.incoming }.sumOf { it.amount }

    val avgWater = waterPerDay.average().toInt()
    val daysMet = waterPerDay.count { it >= target }
    val df = remember { DecimalFormat("#,##0") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        LargeTitle("Stats", "Last 7 days")

        SectionTitle("MONEY")
        GroupCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    LegendDot(RobeYellow, "Received")
                    LegendDot(RobeGray, "Sent")
                }
                Gap(12)
                BarChart(
                    series = listOf(receivedPerDay, sentPerDay),
                    colors = listOf(RobeYellow, RobeGray),
                    labels = labels
                )
            }
        }
        Gap(12)
        GroupCard {
            CardRow("Received this week", "+" + naira(receivedPerDay.sum()))
            RowDivider()
            CardRow("Sent this week", "−" + naira(sentPerDay.sum()), RobeWhite)
            RowDivider()
            CardRow("Received this month", "+" + naira(monthReceived))
            RowDivider()
            CardRow("Sent this month", "−" + naira(monthSent), RobeWhite)
        }

        Gap(24)
        SectionTitle("WATER")
        GroupCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    LegendDot(RobeYellow, "Drunk")
                    LegendDot(RobeGray, "Target")
                }
                Gap(12)
                BarChart(
                    series = listOf(waterPerDay.map { it.toDouble() }),
                    colors = listOf(RobeYellow),
                    labels = labels,
                    targetLine = target.toDouble()
                )
            }
        }
        Gap(12)
        GroupCard {
            CardRow("Daily average", "${df.format(avgWater)} ml")
            RowDivider()
            CardRow("Days target met", "$daysMet of 7")
        }

        Gap(32)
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
        Text(text = label, color = RobeGray, fontSize = 13.sp)
    }
}

@Composable
private fun BarChart(
    series: List<List<Double>>,
    colors: List<Color>,
    labels: List<String>,
    targetLine: Double? = null
) {
    val maxValue = (series.flatten() + listOfNotNull(targetLine))
        .maxOrNull()
        ?.takeIf { it > 0 } ?: 1.0

    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            val count = labels.size
            val slot = size.width / count
            val groupWidth = slot * 0.6f
            val barWidth = groupWidth / series.size
            val radius = CornerRadius(4.dp.toPx())

            series.forEachIndexed { s, values ->
                values.forEachIndexed { i, value ->
                    val h = (value / maxValue).toFloat() * size.height
                    val left = i * slot + (slot - groupWidth) / 2f + s * barWidth
                    drawRoundRect(
                        color = colors[s],
                        topLeft = Offset(left, size.height - h),
                        size = Size(barWidth * 0.85f, h),
                        cornerRadius = radius
                    )
                }
            }

            targetLine?.let { t ->
                val y = size.height - (t / maxValue).toFloat() * size.height
                drawLine(
                    color = RobeGray,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        ) {
            labels.forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    color = RobeGray,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
