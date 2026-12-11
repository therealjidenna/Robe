package com.therealjidenna.robe

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DecimalFormat

@Composable
fun WaterScreen() {
    val ctx = LocalContext.current
    val v = Store.version.intValue
    val today = todayKey()
    val drunk = remember(v) { Store.waterOn(ctx, today) }
    val target = remember(v) { Store.waterTarget(ctx) }
    val hasWeight = remember(v) { Store.weight(ctx) > 0 }
    val reminders = remember(v) { Store.remindersOn(ctx) }
    val progress = (drunk.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    val df = remember { DecimalFormat("#,##0") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        LargeTitle("Water", "Today")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            WaterRing(progress = progress, modifier = Modifier.size(220.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${df.format(drunk)} ml",
                    color = RobeWhite,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "of ${df.format(target)} ml",
                    color = RobeGray,
                    fontSize = 15.sp
                )
                Gap(4)
                Text(
                    text = if (drunk >= target) "Goal reached" else "${(progress * 100).toInt()}%",
                    color = RobeYellow,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Gap(16)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PillButton("+150 ml", Modifier.weight(1f)) { Store.addWater(ctx, 150) }
            PillButton("+250 ml", Modifier.weight(1f)) { Store.addWater(ctx, 250) }
            PillButton("+500 ml", Modifier.weight(1f)) { Store.addWater(ctx, 500) }
        }
        Gap(10)
        PillButton("Remove 250 ml", Modifier.fillMaxWidth(), filled = false) {
            Store.addWater(ctx, -250)
        }

        Gap(24)
        SectionTitle("TODAY")
        GroupCard {
            CardRow("Daily target", "${df.format(target)} ml")
            RowDivider()
            CardRow("Remaining", "${df.format(maxOf(0, target - drunk))} ml")
            RowDivider()
            CardRow(
                "Reminders",
                if (reminders) "Every 2 hrs" else "Off",
                if (reminders) RobeYellow else RobeGray
            )
        }

        if (!hasWeight) {
            FootNote("Add your weight in Settings for a personal target. Using 2,500 ml for now.")
        }

        Gap(32)
    }
}

@Composable
private fun WaterRing(progress: Float, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 18.dp.toPx()
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        drawArc(
            color = RobeCard,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke)
        )
        drawArc(
            color = RobeYellow,
            startAngle = -90f,
            sweepAngle = 360f * progress,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}
