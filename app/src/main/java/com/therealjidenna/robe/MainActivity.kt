package com.therealjidenna.robe

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            Store.refresh()
            try {
                WaterReminder.schedule(this)
            } catch (e: Throwable) {
                CrashLogger.record(this, e)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            RobeTheme {
                var report by remember { mutableStateOf(CrashLogger.last(this@MainActivity)) }
                val current = report
                if (current != null) {
                    CrashScreen(
                        report = current,
                        onContinue = {
                            CrashLogger.clear(this@MainActivity)
                            report = null
                        }
                    )
                } else {
                    RobeApp(onRequestPermissions = { requestAppPermissions() })
                }
            }
        }

        try {
            WaterReminder.createChannel(this)
            WaterReminder.schedule(this)
        } catch (e: Throwable) {
            CrashLogger.record(this, e)
        }

        try {
            if (savedInstanceState == null && !Store.askedPermissions(this)) {
                Store.setAskedPermissions(this)
                requestAppPermissions()
            }
        } catch (e: Throwable) {
            CrashLogger.record(this, e)
        }
    }

    override fun onResume() {
        super.onResume()
        Store.refresh()
    }

    private fun requestAppPermissions() {
        val perms = mutableListOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS
        )
        if (Build.VERSION.SDK_INT >= 33) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }
}

private val tabLabels = listOf("Money", "Water", "Diet", "Stats")

@Composable
fun RobeApp(onRequestPermissions: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RobeBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (tab) {
                    0 -> MoneyScreen()
                    1 -> WaterScreen()
                    2 -> DietScreen()
                    else -> StatsScreen()
                }
                IconButton(
                    onClick = { showSettings = true },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp, end = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = RobeYellow
                    )
                }
            }
            TabBar(selected = tab, onSelect = { tab = it })
        }

        if (showSettings) {
            SettingsScreen(
                onClose = { showSettings = false },
                onRequestPermissions = onRequestPermissions
            )
        }
    }

    BackHandler(enabled = showSettings) { showSettings = false }
}

@Composable
private fun TabBar(selected: Int, onSelect: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(RobeBar)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(RobeDivider)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 8.dp, bottom = 6.dp)
        ) {
            tabLabels.forEachIndexed { i, label ->
                val color = if (i == selected) RobeYellow else RobeGray
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TabIcon(index = i, color = color)
                    Text(
                        text = label,
                        color = color,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun TabIcon(index: Int, color: Color) {
    if (index == 0) {
        Box(
            modifier = Modifier.size(26.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "₦",
                color = color,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
    } else {
        Canvas(modifier = Modifier.size(26.dp)) {
            val w = size.width
            val h = size.height
            when (index) {
                1 -> {
                    val drop = Path().apply {
                        moveTo(w * 0.5f, h * 0.08f)
                        cubicTo(w * 0.5f, h * 0.08f, w * 0.15f, h * 0.5f, w * 0.15f, h * 0.64f)
                        cubicTo(w * 0.15f, h * 0.84f, w * 0.31f, h * 0.95f, w * 0.5f, h * 0.95f)
                        cubicTo(w * 0.69f, h * 0.95f, w * 0.85f, h * 0.84f, w * 0.85f, h * 0.64f)
                        cubicTo(w * 0.85f, h * 0.5f, w * 0.5f, h * 0.08f, w * 0.5f, h * 0.08f)
                        close()
                    }
                    drawPath(path = drop, color = color)
                }
                2 -> {
                    drawArc(
                        color = color,
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(w * 0.1f, h * 0.2f),
                        size = Size(w * 0.8f, h * 0.7f)
                    )
                    drawLine(
                        color = color,
                        start = Offset(w * 0.05f, h * 0.55f),
                        end = Offset(w * 0.95f, h * 0.55f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = color,
                        start = Offset(w * 0.4f, h * 0.1f),
                        end = Offset(w * 0.4f, h * 0.38f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = color,
                        start = Offset(w * 0.6f, h * 0.1f),
                        end = Offset(w * 0.6f, h * 0.38f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                else -> {
                    val bw = w * 0.2f
                    val r = CornerRadius(2.dp.toPx())
                    drawRoundRect(color, Offset(w * 0.12f, h * 0.5f), Size(bw, h * 0.4f), r)
                    drawRoundRect(color, Offset(w * 0.4f, h * 0.15f), Size(bw, h * 0.75f), r)
                    drawRoundRect(color, Offset(w * 0.68f, h * 0.35f), Size(bw, h * 0.55f), r)
                }
            }
        }
    }
}
