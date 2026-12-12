package com.therealjidenna.robe

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableIntStateOf
import org.json.JSONArray
import org.json.JSONObject
import java.text.DecimalFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class Txn(
    val id: String,
    val amount: Double,
    val incoming: Boolean,
    val note: String,
    val time: Long,
    val fromSms: Boolean
)

fun naira(value: Double): String = "₦" + DecimalFormat("#,##0.##").format(value)

fun dayKey(time: Long): String =
    Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalDate().toString()

fun todayKey(): String = LocalDate.now().toString()

fun dayLabel(day: LocalDate): String {
    val today = LocalDate.now()
    return when (day) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> day.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))
    }
}

object Store {
    private const val PREFS = "robe_store"

    val version = mutableIntStateOf(0)

    private fun prefs(c: Context): SharedPreferences =
        c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun refresh() {
        version.intValue = version.intValue + 1
    }

    // ---------- Money ----------

    @Synchronized
    fun transactions(c: Context): List<Txn> {
        val arr = JSONArray(prefs(c).getString("txns", "[]") ?: "[]")
        val list = mutableListOf<Txn>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                Txn(
                    id = o.getString("id"),
                    amount = o.getDouble("amount"),
                    incoming = o.getBoolean("in"),
                    note = o.optString("note", ""),
                    time = o.getLong("time"),
                    fromSms = o.optBoolean("sms", false)
                )
            )
        }
        return list.sortedByDescending { it.time }
    }

    private fun saveTxns(c: Context, list: List<Txn>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("amount", t.amount)
                put("in", t.incoming)
                put("note", t.note)
                put("time", t.time)
                put("sms", t.fromSms)
            })
        }
        prefs(c).edit().putString("txns", arr.toString()).apply()
        refresh()
    }

    private fun deletedIds(c: Context): MutableSet<String> {
        val arr = JSONArray(prefs(c).getString("deleted", "[]") ?: "[]")
        return (0 until arr.length()).map { arr.getString(it) }.toMutableSet()
    }

    @Synchronized
    fun addTxn(c: Context, t: Txn): Boolean {
        if (t.id in deletedIds(c)) return false
        val list = transactions(c).toMutableList()
        if (list.any { it.id == t.id }) return false
        list.add(t)
        saveTxns(c, list)
        return true
    }

    @Synchronized
    fun deleteTxn(c: Context, id: String) {
        val deleted = deletedIds(c)
        deleted.add(id)
        prefs(c).edit().putString("deleted", JSONArray(deleted.toList()).toString()).apply()
        saveTxns(c, transactions(c).filter { it.id != id })
    }

    fun txnsOn(c: Context, day: String): List<Txn> =
        transactions(c).filter { dayKey(it.time) == day }

    // ---------- Water ----------

    fun waterOn(c: Context, day: String): Int {
        val o = JSONObject(prefs(c).getString("water", "{}") ?: "{}")
        return o.optInt(day, 0)
    }

    @Synchronized
    fun addWater(c: Context, ml: Int) {
        val o = JSONObject(prefs(c).getString("water", "{}") ?: "{}")
        val day = todayKey()
        o.put(day, maxOf(0, o.optInt(day, 0) + ml))
        prefs(c).edit().putString("water", o.toString()).apply()
        refresh()
    }

    fun weight(c: Context): Int = prefs(c).getInt("weight", 0)

    fun setWeight(c: Context, kg: Int) {
        prefs(c).edit().putInt("weight", kg).apply()
        refresh()
    }

    fun waterTarget(c: Context): Int {
        val w = weight(c)
        if (w <= 0) return 2500
        val raw = w * 35
        return ((raw + 25) / 50) * 50
    }

    fun remindersOn(c: Context): Boolean = prefs(c).getBoolean("reminders", true)

    fun setReminders(c: Context, on: Boolean) {
        prefs(c).edit().putBoolean("reminders", on).apply()
        refresh()
    }

    // ---------- Diet ----------

    fun goal(c: Context): Int = prefs(c).getInt("goal", 1)

    fun setGoal(c: Context, goal: Int) {
        prefs(c).edit().putInt("goal", goal).apply()
        refresh()
    }

    fun mealsDone(c: Context, day: String): Set<Int> {
        val o = JSONObject(prefs(c).getString("diet", "{}") ?: "{}")
        val arr = o.optJSONArray(day) ?: return emptySet()
        return (0 until arr.length()).map { arr.getInt(it) }.toSet()
    }

    @Synchronized
    fun toggleMeal(c: Context, day: String, index: Int) {
        val o = JSONObject(prefs(c).getString("diet", "{}") ?: "{}")
        val current = mealsDone(c, day).toMutableSet()
        if (!current.add(index)) current.remove(index)
        o.put(day, JSONArray(current.toList()))
        prefs(c).edit().putString("diet", o.toString()).apply()
        refresh()
    }

    // ---------- First launch ----------

    fun askedPermissions(c: Context): Boolean = prefs(c).getBoolean("asked_perms", false)

    fun setAskedPermissions(c: Context) {
        prefs(c).edit().putBoolean("asked_perms", true).apply()
    }
}
