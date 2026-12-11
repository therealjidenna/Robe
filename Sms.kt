package com.therealjidenna.robe

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat

fun hasSmsRead(c: Context): Boolean =
    ContextCompat.checkSelfPermission(c, Manifest.permission.READ_SMS) ==
        PackageManager.PERMISSION_GRANTED

fun hasSmsReceive(c: Context): Boolean =
    ContextCompat.checkSelfPermission(c, Manifest.permission.RECEIVE_SMS) ==
        PackageManager.PERMISSION_GRANTED

object SmsParser {
    private val labeledAmount =
        Regex("""(?i)\b(?:amt|amount|amnt)\b\s*[:\-]?\s*(?:ngn|₦|n)?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""")
    private val currencyAmount =
        Regex("""(?i)(?:ngn|₦|\bn)\s?([0-9][0-9,]*(?:\.[0-9]{1,2})?)""")
    private val strongCredit = Regex("""(?i)\b(?:cr|credit|credited)\b""")
    private val strongDebit = Regex("""(?i)\b(?:dr|debit|debited)\b""")
    private val weakCredit = Regex("""(?i)\b(?:received|deposit|inflow)\b""")
    private val weakDebit = Regex("""(?i)\b(?:withdrawal|purchase|pos|sent|outflow)\b""")
    private val bankHint = Regex("""(?i)\b(?:acct|a/c|account|bal|avail|alert|txn|transaction)\b""")
    private val otpHint = Regex("""(?i)\b(?:otp|one[- ]time|token|password|pin)\b""")
    private val description = Regex("""(?i)\b(?:desc|narration|details)\s*[:\-]\s*([^\n]+)""")
    private val descCut = Regex("""(?i)\s(?:avail|bal|date|time)\b""")

    fun parse(body: String, time: Long): Txn? {
        val text = body.replace('\n', ' ')
        if (otpHint.containsMatchIn(text)) return null
        if (!bankHint.containsMatchIn(text)) return null
        val incoming = direction(text) ?: return null
        val amount = findAmount(text) ?: return null

        val rawNote = description.find(body)?.groupValues?.get(1) ?: ""
        val cleanNote = rawNote.split(descCut)[0].trim().take(40)
        val note = cleanNote.ifBlank { if (incoming) "Bank credit" else "Bank debit" }

        val id = "sms_" + body.trim().hashCode() + "_" + dayKey(time)
        return Txn(id, amount, incoming, note, time, true)
    }

    private fun direction(text: String): Boolean? {
        val c = strongCredit.find(text)?.range?.first
        val d = strongDebit.find(text)?.range?.first
        if (c != null && d != null) return c < d
        if (c != null) return true
        if (d != null) return false

        val wc = weakCredit.find(text)?.range?.first
        val wd = weakDebit.find(text)?.range?.first
        if (wc != null && wd != null) return wc < wd
        if (wc != null) return true
        if (wd != null) return false
        return null
    }

    private fun findAmount(text: String): Double? {
        labeledAmount.find(text)?.let { m ->
            toAmount(m.groupValues[1])?.let { return it }
        }
        for (m in currencyAmount.findAll(text)) {
            val start = maxOf(0, m.range.first - 12)
            val before = text.substring(start, m.range.first).lowercase()
            if ("bal" in before || "avail" in before) continue
            val value = toAmount(m.groupValues[1])
            if (value != null) return value
        }
        return null
    }

    private fun toAmount(s: String): Double? =
        s.replace(",", "").toDoubleOrNull()?.takeIf { it > 0 }
}

object SmsImporter {
    fun importRecent(c: Context, days: Int): Int {
        if (!hasSmsRead(c)) return 0
        val since = System.currentTimeMillis() - days * 24L * 60L * 60L * 1000L
        var added = 0
        val cursor = c.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Sms.BODY, Telephony.Sms.DATE),
            "${Telephony.Sms.DATE} >= ?",
            arrayOf(since.toString()),
            "${Telephony.Sms.DATE} ASC"
        ) ?: return 0

        cursor.use {
            while (it.moveToNext()) {
                val body = it.getString(0) ?: continue
                val date = it.getLong(1)
                val txn = SmsParser.parse(body, date)
                if (txn != null && Store.addTxn(c, txn)) added++
            }
        }
        return added
    }
}

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val grouped = messages.groupBy { it.originatingAddress ?: "" }
        for ((_, parts) in grouped) {
            val body = parts.joinToString("") { it.messageBody ?: "" }
            val time = parts.first().timestampMillis
            SmsParser.parse(body, time)?.let { Store.addTxn(context, it) }
        }
    }
}
