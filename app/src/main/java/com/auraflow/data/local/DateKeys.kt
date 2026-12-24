package com.auraflow.data.local

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Local-calendar day keys used by the habit completion log. */
object DateKeys {
    private val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun key(timeMillis: Long = System.currentTimeMillis()): String = dayFormat.format(java.util.Date(timeMillis))

    fun today(): String = key()

    fun daysAgo(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return key(cal.timeInMillis)
    }

    fun dateMillis(daysFromToday: Int, hourOfDay: Int = 12, minute: Int = 0): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysFromToday)
        cal.set(Calendar.HOUR_OF_DAY, hourOfDay)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun shiftDays(baseMillis: Long, days: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = baseMillis
        cal.add(Calendar.DAY_OF_YEAR, days)
        return cal.timeInMillis
    }

    fun keyToMillis(dayKey: String): Long? = runCatching { dayFormat.parse(dayKey)?.time }.getOrNull()

    fun daysBetween(fromKey: String, toKey: String): Int {
        val from = keyToMillis(fromKey) ?: return 0
        val to = keyToMillis(toKey) ?: return 0
        val a = Calendar.getInstance().apply { timeInMillis = from }
        val b = Calendar.getInstance().apply { timeInMillis = to }
        var diff = 0
        while (a.before(b) && diff < 3650) {
            a.add(Calendar.DAY_OF_YEAR, 1)
            diff++
        }
        while (b.before(a) && diff > -3650) {
            b.add(Calendar.DAY_OF_YEAR, 1)
            diff--
        }
        return diff
    }
}

/** Consecutive completed days ending today (or yesterday if today is still open). */
fun calculateStreak(completionKeys: Set<String>, todayKey: String = DateKeys.today()): Int {
    if (completionKeys.isEmpty()) return 0
    val cursor = if (completionKeys.contains(todayKey)) todayKey else DateKeys.daysAgo(1)
    if (!completionKeys.contains(cursor)) return 0
    var streak = 0
    var current = cursor
    while (completionKeys.contains(current) && streak < 3650) {
        streak++
        current = DateKeys.key(DateKeys.shiftDays(DateKeys.keyToMillis(current) ?: return streak, -1))
    }
    return streak
}
