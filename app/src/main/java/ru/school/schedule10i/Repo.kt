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
    const val K_TEACHERS = "teachers"
    const val K_ROOMS = "rooms"
    const val K_PAST = "past"
    const val K_SEP = "sep"
    const val K_OVR = "ovr"
    const val K_CACHE = "cache_json"
    const val K_STAMP = "cache_stamp"
    const val K_MINUTES = "minutes"
    const val K_NOWMODE = "now_mode"

    // переименовано: в цветной версии "theme" был Boolean
    const val K_THEME = "mono_theme"
    const val K_TONE = "mono_tone"
    const val K_RADIUS = "mono_radius"
    const val K_SHADOW = "mono_shadow"
    const val K_FONT = "mono_font"
    const val K_FS = "mono_fs"
    const val K_HEAD = "mono_head"
    const val K_DENS = "mono_dens"
    const val K_DIV = "mono_div"
    const val K_NUM = "mono_num"
    const val K_TCH = "mono_tch"
    const val K_REM = "mono_rem"
    const val K_CUR = "mono_cur"

    const val DEF_URL = "https://iq-monster.github.io/school-schedule/schedule.json"
    const val DEF_OVR = "англ=206/204, информ=203/306"
    val ZONE: ZoneId = ZoneId.of("Asia/Yekaterinburg")

    private val MON_GEN = listOf("января","февраля","марта","апреля","мая","июня","июля","августа","сентября","октября","ноября","декабря")
    private val MON_MAP = MON_GEN.withIndex().associate { it.value to it.index + 1 }
    private val WD_SHORT = listOf("пн","вт","ср","чт","пт","сб","вс")
    private val WD_UPPER = listOf("ПОНЕДЕЛЬНИК","ВТОРНИК","СРЕДА","ЧЕТВЕРГ","ПЯТНИЦА","СУББОТА","ВОСКРЕСЕНЬЕ")

    fun prefs(c: Context): SharedPreferences =
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // безопасное чтение: если тип значения не совпал — берём умолчание, а не падаем
    private fun str(c: Context, k: String, d: String): String =
        try { prefs(c).getString(k, d) ?: d } catch (e: Exception) { d }

    private fun int(c: Context, k: String, d: Int): Int =
        try { prefs(c).getInt(k, d) } catch (e: Exception) { d }

    private fun bool(c: Context, k: String, d: Boolean): Boolean =
        try { prefs(c).getBoolean(k, d) } catch (e: Exception) { d }

    private fun lng(c: Context, k: String, d: Long): Long =
        try { prefs(c).getLong(k, d) } catch (e: Exception) { d }

    fun url(c: Context) = str(c, K_URL, DEF_URL)
    fun myClass(c: Context) = str(c, K_CLASS, "10 и")
    fun switchHour(c: Context) = int(c, K_SWITCH, 17)
    fun teachers(c: Context) = bool(c, K_TEACHERS, true)
    fun rooms(c: Context) = bool(c, K_ROOMS, true)
    fun past(c: Context) = str(c, K_PAST, "dim")
    fun sep(c: Context) = str(c, K_SEP, " / ")
    fun ovr(c: Context) = str(c, K_OVR, DEF_OVR)
    fun minutes(c: Context) = int(c, K_MINUTES, 30)
    fun nowMode(c: Context) = str(c, K_NOWMODE, "bar")
    fun theme(c: Context) = str(c, K_THEME, "paper")
    fun tone(c: Context) = int(c, K_TONE, 0)
    fun radius(c: Context) = int(c, K_RADIUS, 0)
    fun shadow(c: Context) = str(c, K_SHADOW, "none")
    fun font(c: Context) = str(c, K_FONT, "grotesk")
    fun fs(c: Context) = int(c, K_FS, 15)
    fun head(c: Context) = str(c, K_HEAD, "both")
    fun dens(c: Context) = str(c, K_DENS, "norm")
    fun div(c: Context) = str(c, K_DIV, "line")
    fun num(c: Context) = str(c, K_NUM, "square")
    fun tch(c: Context) = str(c, K_TCH, "right")
    fun rem(c: Context) = str(c, K_REM, "invert")
    fun cur(c: Context) = str(c, K_CUR, "bar")

    fun now(): ZonedDateTime = ZonedDateTime.now(ZONE)
    fun nowMinutes(): Int = now().hour * 60 + now().minute
    fun hhmm(m: Int): String = String.format("%02d:%02d", m / 60, m % 60)

    fun parseRuDate(s: String?): LocalDate? {
        val m = Regex("(\\d{1,2})\\s+([А-Яа-яЁё]+)\\s+(\\d{4})").find(s ?: "") ?: return null
        val mo = MON_MAP[m.groupValues[2].lowercase()] ?: return null
        return try {
            LocalDate.of(m.groupValues[3].toInt(), mo, m.groupValues[1].toInt())
        } catch (e: Exception) { null }
    }

    fun resolveDate(c: Context, day: Day): LocalDate {
        val today = now().toLocalDate()
        val p = parseRuDate(day.header)
        if (p != null && !p.isBefore(today)) return p
        return if (now().hour >= switchHour(c)) today.plusDays(1) else today
    }

    fun dateLabel(d: LocalDate) =
        WD_SHORT[d.dayOfWeek.value - 1] + ", " + d.dayOfMonth + " " + MON_GEN[d.monthValue - 1]

    fun weekdayUpper(d: LocalDate) = WD_UPPER[d.dayOfWeek.value - 1]

    fun tagFor(c: Context, d: LocalDate, weekend: Boolean): String {
        val t = now().toLocalDate()
        return when {
            weekend -> "ВЫХОДНОЙ"
            d == t -> "СЕГОДНЯ"
            d == t.plusDays(1) -> "ЗАВТРА"
            else -> weekdayUpper(d)
        }
    }

    fun load(c: Context): Day? {
        val raw = str(c, K_CACHE, "")
        if (raw.isBlank()) return null
        return try { Parser.parse(raw, myClass(c), ovr(c)) } catch (e: Exception) { null }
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
            conn.setRequestProperty("User-Agent", "Schedule10iWidget/2.1")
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
        val t = lng(c, K_STAMP, 0L)
        if (t == 0L) return "нет данных"
        val z = java.time.Instant.ofEpochMilli(t).atZone(ZONE)
        return String.format("обновлено %02d:%02d", z.hour, z.minute)
    }
}
