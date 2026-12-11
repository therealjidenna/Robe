package com.therealjidenna.robe

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat

@Composable
fun SettingsScreen(onClose: () -> Unit, onRequestPermissions: () -> Unit) {
    val ctx = LocalContext.current
    val v = Store.version.intValue
    var weightText by remember {
        mutableStateOf(Store.weight(ctx).takeIf { it > 0 }?.toString() ?: "")
    }
    val reminders = remember(v) { Store.remindersOn(ctx) }
    val smsOk = remember(v) { hasSmsRead(ctx) && hasSmsReceive(ctx) }
    val notifOk = remember(v) { NotificationManagerCompat.from(ctx).areNotificationsEnabled() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RobeBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = "Done",
                color = RobeYellow,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clickable { onClose() }
                    .padding(8.dp)
            )
        }

        LargeTitle("Settings", "Robe")

        SectionTitle("YOU")
        GroupCard {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { input ->
                        weightText = input.filter { it.isDigit() }.take(3)
                        Store.setWeight(ctx, weightText.toIntOrNull() ?: 0)
                    },
                    label = { Text("Weight (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = robeFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        FootNote("Used to work out your daily water target.")

        Gap(24)
        SectionTitle("REMINDERS")
        GroupCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Water reminders",
                    color = RobeWhite,
                    fontSize = 17.sp,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = reminders,
                    onCheckedChange = {
                        Store.setReminders(ctx, it)
                        WaterReminder.schedule(ctx)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = RobeBlack,
                        checkedTrackColor = RobeYellow,
                        uncheckedThumbColor = RobeGray,
                        uncheckedTrackColor = RobeCardHigh,
                        uncheckedBorderColor = RobeCardHigh
                    )
                )
            }
        }
        FootNote("Every 2 hours from 8am to 10pm, only when you're behind your target.")

        Gap(24)
        SectionTitle("PERMISSIONS")
        GroupCard {
            CardRow(
                label = "Bank SMS alerts",
                value = if (smsOk) "Allowed" else "Allow",
                valueColor = if (smsOk) RobeGray else RobeYellow,
                onClick = if (smsOk) null else onRequestPermissions
            )
            RowDivider()
            CardRow(
                label = "Notifications",
                value = if (notifOk) "Allowed" else "Allow",
                valueColor = if (notifOk) RobeGray else RobeYellow,
                onClick = if (notifOk) null else onRequestPermissions
            )
            RowDivider()
            CardRow(
                label = "Open Android app settings",
                value = "›",
                onClick = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", ctx.packageName, null)
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ctx.startActivity(intent)
                }
            )
        }
        FootNote("If tapping Allow does nothing, turn the permission on from Android app settings.")

        Gap(24)
        FootNote("Everything stays on this phone. Robe has no internet access.")
        Gap(32)
    }
}
