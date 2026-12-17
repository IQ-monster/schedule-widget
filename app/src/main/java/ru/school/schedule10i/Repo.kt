package ru.school.schedule10i

import android.content.Context
import android.content.SharedPreferences
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

object Repo {
    const val PREFS = "schedule_prefs"

    const val K_URL = "url"
    const val K_CLASS = "class"
    const val K_SWITCH = "switch_hour"
    const val K_MINUTES = "minutes"

    const val K_OVR = "glass_ovr"
    const val K_SEP = "glass_sep"
    const val K_CACHE = "glass_cache"
    const val K_STAMP = "glass_stamp"
    const val K_TINT = "glass_tint"
    const val K_FS = "glass_fs"
    const val K_NOW = "glass_now"
    const val K_TCH = "glass_tch"
    const val K_NUM = "glass_num"
    const val K_DIV = "glass_div"
    const val K_CUR = "glass_cur"
    const val K_ROOMS = "glass_rooms"
    const val K_PAST = "glass_past"

    const val DEF_URL = "https://iq-monster.github.io/school-schedule/schedule.json"
    const val DEF_OVR = "англ=206/204, информ=203/306"

    val ZONE: ZoneId = ZoneId.of("Asia/Yekaterinburg")

    private val MON_GEN = listOf("января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря")
    private val MON_MAP = MON_GEN.withIndex().associate { it.value to it.index + 1 }
    private val WD_SHORT = listOf("пн", "вт", "ср", "чт", "пт", "сб", "вс")
    private val WD_UPPER = listOf("ПОНЕДЕЛЬНИК", "ВТОРНИК", "СРЕДА", "ЧЕТВЕРГ", "ПЯТНИЦА", "СУББОТА", "ВОСКРЕСЕНЬЕ")

    fun prefs(c: Context): SharedPreferences = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun str(c: Context, k: String, d: String): String {
        return try { prefs(c).getString(k, d) ?: d } catch (e: Exception) { d }
    }

    private fun int(c: Context, k: String, d: Int): Int {
        return try { prefs(c).getInt(k, d) } catch (e: Exception) { d }
    }

    private fun bool(c: Context, k: String, d: Boolean): Boolean {
        return try { prefs(c).getBoolean(k, d) } catch (e: Exception) { d }
    }

    private fun long(c: Context, k: String, d: Long): Long {
        return try { prefs(c).getLong(k, d) } catch (e: Exception) { d }
    }

    fun url(c: Context): String = str(c, K_URL, DEF_URL)
    fun myClass(c: Context): String = str(c, K_CLASS, "10 и")
    fun switchHour(c: Context): Int = int(c, K_SWITCH, 17)
    fun minutes(c: Context): Int = int(c, K_MINUTES, 30)
    fun ovr(c: Context): String = str(c, K_OVR, DEF_OVR)
    fun sep(c: Context): String = str(c, K_SEP, " / ")

    fun tint(c: Context): String = str(c, K_TINT, "dark")
    fun fs(c: Context): Int = int(c, K_FS, 15)
    fun nowMode(c: Context): String = str(c, K_NOW, "off")
    fun tch(c: Context): String = str(c, K_TCH, "right")
    fun numStyle(c: Context): String = str(c, K_NUM, "soft")
    fun div(c: Context): String = str(c, K_DIV, "none")
    fun cur(c: Context): String = str(c, K_CUR, "glow")
    fun rooms(c: Context): Boolean = bool(c, K_ROOMS, true)
    fun dimPast(c: Context): Boolean = bool(c, K_PAST, true)

    fun now(): ZonedDateTime = ZonedDateTime.now(ZONE)

    fun nowMinutes(): Int {
        val z = now()
        return z.hour * 60 + z.minute
    }

    fun hhmm(m: Int): String = String.format("%02d:%02d", m / 60, m % 60)

    fun parseRuDate(s: String?): LocalDate? {
        val m = Regex("(\\d{1,2})\\s+([А-Яа-яЁё]+)\\s+(\\d{4})").find(s ?: "") ?: return null
        val mo = MON_MAP[m.groupValues[2].lowercase()] ?: return null
        return try {
            LocalDate.of(m.groupValues[3].toInt(), mo, m.groupValues[1].toInt())
        } catch (e: Exception) {
            null
        }
    }

    fun resolveDate(c: Context, day: Day): LocalDate {
        val today = now().toLocalDate()
        val parsed = parseRuDate(day.header)
        if (parsed != null && !parsed.isBefore(today)) return parsed
        return if (now().hour >= switchHour(c)) today.plusDays(1) else today
    }

    fun dateLabel(d: LocalDate): String {
        return WD_SHORT[d.dayOfWeek.value - 1] + ", " + d.dayOfMonth + " " + MON_GEN[d.monthValue - 1]
    }

    fun weekdayUpper(d: LocalDate): String = WD_UPPER[d.dayOfWeek.value - 1]

    fun tagFor(d: LocalDate, weekend: Boolean): String {
        val today = now().toLocalDate()
        return when {
            weekend -> "ВЫХОДНОЙ"
            d == today -> "СЕГОДНЯ"
            d == today.plusDays(1) -> "ЗАВТРА"
            else -> weekdayUpper(d)
        }
    }

    fun load(c: Context): Day? {
        val raw = str(c, K_CACHE, "")
        if (raw.isBlank()) return null
        return try {
            Parser.parse(raw, myClass(c), ovr(c))
        } catch (e: Exception) {
            null
        }
    }

    fun fetch(c: Context): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(url(c)).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 12000
            conn.readTimeout = 12000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("Cache-Control", "no-cache")
            conn.setRequestProperty("User-Agent", "Schedule10iWidget/4.0")
            if (conn.responseCode !in 200..299) return false
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (Parser.parse(text, myClass(c), ovr(c)) == null) return false
            prefs(c).edit().putString(K_CACHE, text).putLong(K_STAMP, System.currentTimeMillis()).apply()
            true
        } catch (e: Exception) {
            false
        } finally {
            conn?.disconnect()
        }
    }

    fun stampText(c: Context): String {
        val t = long(c, K_STAMP, 0L)
        if (t == 0L) return "нет данных · нажми ⟳"
        val z = java.time.Instant.ofEpochMilli(t).atZone(ZONE)
        return String.format("обновлено %02d:%02d · 1-я смена", z.hour, z.minute)
    }
}
