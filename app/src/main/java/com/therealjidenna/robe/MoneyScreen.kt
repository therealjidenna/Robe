package com.therealjidenna.robe

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@Composable
fun MoneyScreen() {
    val ctx = LocalContext.current
    val v = Store.version.intValue
    var day by remember { mutableStateOf(LocalDate.now()) }
    val key = day.toString()
    val txns = remember(v, key) { Store.txnsOn(ctx, key) }
    val sent = txns.filter { !it.incoming }.sumOf { it.amount }
    val received = txns.filter { it.incoming }.sumOf { it.amount }
    val net = received - sent

    var showAdd by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Txn?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val timeFmt = remember { DateTimeFormatter.ofPattern("h:mm a") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        LargeTitle("Money", dayLabel(day))

        DaySwitcher(day = day, onChange = { day = it })
        Gap(16)

        GroupCard {
            CardRow("Sent", "−" + naira(sent), RobeWhite)
            RowDivider()
            CardRow("Received", "+" + naira(received))
            RowDivider()
            CardRow(
                "Net change",
                (if (net < 0) "−" else "+") + naira(abs(net)),
                if (net < 0) RobeWhite else RobeYellow
            )
        }

        Gap(16)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PillButton("Add entry", Modifier.weight(1f)) { showAdd = true }
            PillButton("Import bank SMS", Modifier.weight(1f), filled = false) {
                if (!hasSmsRead(ctx)) {
                    status = "Allow SMS access in Settings first."
                } else {
                    status = "Checking your messages…"
                    scope.launch {
                        val n = withContext(Dispatchers.IO) {
                            SmsImporter.importRecent(ctx, 30)
                        }
                        status = if (n == 0) {
                            "No new bank alerts found in the last 30 days."
                        } else {
                            "Added $n bank alert${if (n == 1) "" else "s"}."
                        }
                    }
                }
            }
        }

        status?.let { FootNote(it) }

        Gap(24)
        SectionTitle("TRANSACTIONS")

        if (txns.isEmpty()) {
            GroupCard {
                Text(
                    text = "Nothing recorded for this day.",
                    color = RobeGray,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            GroupCard {
                txns.forEachIndexed { i, t ->
                    val time = Instant.ofEpochMilli(t.time)
                        .atZone(ZoneId.systemDefault())
                        .format(timeFmt)
                    CardRow(
                        label = t.note.ifBlank { if (t.incoming) "Received" else "Sent" },
                        value = (if (t.incoming) "+" else "−") + naira(t.amount),
                        valueColor = if (t.incoming) RobeYellow else RobeWhite,
                        sub = time + if (t.fromSms) " · Bank SMS" else " · Manual",
                        onClick = { toDelete = t }
                    )
                    if (i < txns.lastIndex) RowDivider()
                }
            }
            FootNote("Tap an entry to delete it.")
        }

        Gap(32)
    }

    if (showAdd) {
        AddEntryDialog(
            onDismiss = { showAdd = false },
            onSave = { amount, incoming, note ->
                Store.addTxn(
                    ctx,
                    Txn(
                        id = "m_" + System.currentTimeMillis(),
                        amount = amount,
                        incoming = incoming,
                        note = note,
                        time = timeFor(day),
                        fromSms = false
                    )
                )
                showAdd = false
            }
        )
    }

    toDelete?.let { t ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = RobeCard,
            title = {
                Text("Delete entry?", color = RobeWhite, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = (if (t.incoming) "+" else "−") + naira(t.amount) + " · " + t.note,
                    color = RobeGray
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    Store.deleteTxn(ctx, t.id)
                    toDelete = null
                }) {
                    Text("Delete", color = RobeRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) {
                    Text("Cancel", color = RobeGray)
                }
            }
        )
    }
}

private fun timeFor(day: LocalDate): Long =
    if (day == LocalDate.now()) {
        System.currentTimeMillis()
    } else {
        day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

@Composable
private fun DaySwitcher(day: LocalDate, onChange: (LocalDate) -> Unit) {
    val isToday = day == LocalDate.now()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PillButton("‹  Previous", Modifier.weight(1f), filled = false) {
            onChange(day.minusDays(1))
        }
        PillButton(if (isToday) "Today" else "Next  ›", Modifier.weight(1f), filled = false) {
            if (!isToday) onChange(day.plusDays(1))
        }
    }
}

@Composable
private fun AddEntryDialog(
    onDismiss: () -> Unit,
    onSave: (Double, Boolean, String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var type by remember { mutableIntStateOf(0) }
    val amount = amountText.replace(",", "").toDoubleOrNull()
    val valid = amount != null && amount > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RobeCard,
        title = {
            Text("New entry", color = RobeWhite, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Segmented(listOf("Sent", "Received"), type) { type = it }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (₦)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = robeFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    colors = robeFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (valid) onSave(amount!!, type == 1, note.trim()) },
                enabled = valid
            ) {
                Text(
                    "Save",
                    color = if (valid) RobeYellow else RobeGray,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = RobeGray)
            }
        }
    )
}
