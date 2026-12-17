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
    const val K_URL = "url"; const val K_CLASS = "class"; const val K_SWITCH = "switch_hour"
    const val K_TEACHERS = "teachers"; const val K_ROOMS = "rooms"; const val K_PAST = "past"
    const val K_SEP = "sep"; const val K_OVR = "ovr"; const val K_CACHE = "cache_json"
    const val K_STAMP = "cache_stamp"; const val K_MINUTES = "minutes"; const val K_NOWMODE = "now_mode"
    const val K_THEME = "theme"; const val K_TONE = "tone"; const val K_RADIUS = "radius"
    const val K_SHADOW = "shadow"; const val K_FONT = "font"; const val K_FS = "fs"
    const val K_HEAD = "head"; const val K_DENS = "dens"; const val K_DIV = "div"
    const val K_NUM = "num"; const val K_TCH = "tch"; const val K_REM = "rem"; const val K_CUR = "cur"

    const val DEF_URL = "https://iq-monster.github.io/school-schedule/schedule.json"
    const val DEF_OVR = "англ=206/204, информ=203/306"
    val ZONE: ZoneId = ZoneId.of("Asia/Yekaterinburg")

    private val MON_GEN = listOf("января","февраля","марта","апреля","мая","июня","июля","августа","сентября","октября","ноября","декабря")
    private val MON_MAP = MON_GEN.withIndex().associate { it.value to it.index + 1 }
    private val WD_SHORT = listOf("пн","вт","ср","чт","пт","сб","вс")
    private val WD_UPPER = listOf("ПОНЕДЕЛЬНИК","ВТОРНИК","СРЕДА","ЧЕТВЕРГ","ПЯТНИЦА","СУББОТА","ВОСКРЕСЕНЬЕ")

    fun prefs(c: Context): SharedPreferences = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun url(c: Context) = prefs(c).getString(K_URL, DEF_URL) ?: DEF_URL
    fun myClass(c: Context) = prefs(c).getString(K_CLASS, "10 и") ?: "10 и"
    fun switchHour(c: Context) = prefs(c).getInt(K_SWITCH, 17)
    fun teachers(c: Context) = prefs(c).getBoolean(K_TEACHERS, true)
    fun rooms(c: Context) = prefs(c).getBoolean(K_ROOMS, true)
    fun past(c: Context) = prefs(c).getString(K_PAST, "dim") ?: "dim"
    fun sep(c: Context) = prefs(c).getString(K_SEP, " / ") ?: " / "
    fun ovr(c: Context) = prefs(c).getString(K_OVR, DEF_OVR) ?: DEF_OVR
    fun minutes(c: Context) = prefs(c).getInt(K_MINUTES, 30)
    fun nowMode(c: Context) = prefs(c).getString(K_NOWMODE, "bar") ?: "bar"
    fun theme(c: Context) = prefs(c).getString(K_THEME, "paper") ?: "paper"
    fun tone(c: Context) = prefs(c).getInt(K_TONE, 0)
    fun radius(c: Context) = prefs(c).getInt(K_RADIUS, 0)
    fun shadow(c: Context) = prefs(c).getString(K_SHADOW, "none") ?: "none"
    fun font(c: Context) = prefs(c).getString(K_FONT, "grotesk") ?: "grotesk"
    fun fs(c: Context) = prefs(c).getInt(K_FS, 15)
    fun head(c: Context) = prefs(c).getString(K_HEAD, "both") ?: "both"
    fun dens(c: Context) = prefs(c).getString(K_DENS, "norm") ?: "norm"
    fun div(c: Context) = prefs(c).getString(K_DIV, "line") ?: "line"
    fun num(c: Context) = prefs(c).getString(K_NUM, "square") ?: "square"
    fun tch(c: Context) = prefs(c).getString(K_TCH, "right") ?: "right"
    fun rem(c: Context) = prefs(c).getString(K_REM, "invert") ?: "invert"
    fun cur(c: Context) = prefs(c).getString(K_CUR, "bar") ?: "bar"

    fun now(): ZonedDateTime = ZonedDateTime.now(ZONE)
    fun nowMinutes(): Int = now().hour * 60 + now().minute
    fun hhmm(m: Int): String = String.format("%02d:%02d", m / 60, m % 60)

    fun parseRuDate(s: String?): LocalDate? {
        val m = Regex("(\\d{1,2})\\s+([А-Яа-яЁё]+)\\s+(\\d{4})").find(s ?: "") ?: return null
        val mo = MON_MAP[m.groupValues[2].lowercase()] ?: return null
        return try { LocalDate.of(m.groupValues[3].toInt(), mo, m.groupValues[1].toInt()) } catch (_: Exception) { null }
    }
    fun resolveDate(c: Context, day: Day): LocalDate {
        val today = now().toLocalDate()
        val p = parseRuDate(day.header)
        if (p != null && !p.isBefore(today)) return p
        return if (now().hour >= switchHour(c)) today.plusDays(1) else today
    }
    fun dateLabel(d: LocalDate) = WD_SHORT[d.dayOfWeek.value - 1] + ", " + d.dayOfMonth + " " + MON_GEN[d.monthValue - 1]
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
        val raw = prefs(c).getString(K_CACHE, null) ?: return null
        return Parser.parse(raw, myClass(c), ovr(c))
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
            conn.setRequestProperty("User-Agent", "Schedule10iWidget/2.0")
            if (conn.responseCode !in 200..299) return false
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (Parser.parse(text, myClass(c), ovr(c)) == null) return false
            prefs(c).edit().putString(K_CACHE, text).putLong(K_STAMP, System.currentTimeMillis()).apply()
            true
        } catch (_: Exception) { false } finally { conn?.disconnect() }
    }

    fun stampText(c: Context): String {
        val t = prefs(c).getLong(K_STAMP, 0L)
        if (t == 0L) return "нет данных"
        val z = java.time.Instant.ofEpochMilli(t).atZone(ZONE)
        return String.format("обновлено %02d:%02d", z.hour, z.minute)
    }
}
