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
    const val K_THEME = "theme"
    const val K_TEACHERS = "teachers"
    const val K_ROOMS = "rooms"
    const val K_PAST = "past"
    const val K_SEP = "sep"
    const val K_OVR = "ovr"
    const val K_CACHE = "cache_json"
    const val K_STAMP = "cache_stamp"
    const val K_MINUTES = "minutes"

    const val DEF_URL = "https://iq-monster.github.io/school-schedule/schedule.json"
    const val DEF_OVR = "англ=206/204, информ=203/306"
    val ZONE: ZoneId = ZoneId.of("Asia/Yekaterinburg")

    fun prefs(c: Context): SharedPreferences =
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun url(c: Context) = prefs(c).getString(K_URL, DEF_URL) ?: DEF_URL
    fun myClass(c: Context) = prefs(c).getString(K_CLASS, "10 и") ?: "10 и"
    fun switchHour(c: Context) = prefs(c).getInt(K_SWITCH, 17)
    fun dark(c: Context) = prefs(c).getBoolean(K_THEME, false)
    fun teachers(c: Context) = prefs(c).getBoolean(K_TEACHERS, true)
    fun rooms(c: Context) = prefs(c).getBoolean(K_ROOMS, true)
    fun past(c: Context) = prefs(c).getString(K_PAST, "dim") ?: "dim"
    fun sep(c: Context) = prefs(c).getString(K_SEP, " / ") ?: " / "
    fun ovr(c: Context) = prefs(c).getString(K_OVR, DEF_OVR) ?: DEF_OVR
    fun minutes(c: Context) = prefs(c).getInt(K_MINUTES, 30)

    fun now(): ZonedDateTime = ZonedDateTime.now(ZONE)
    fun nowMinutes(): Int = now().hour * 60 + now().minute
    fun today(): LocalDate = now().toLocalDate()

    fun hhmm(m: Int): String {
        val h = m / 60; val mm = m % 60
        return String.format("%02d:%02d", h, mm)
    }

    fun load(c: Context): Day? {
        val raw = prefs(c).getString(K_CACHE, null) ?: return null
        return Parser.parse(raw, myClass(c), ovr(c))
    }

    fun fetch(c: Context): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            val u = URL(url(c))
            conn = u.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 12000
            conn.readTimeout = 12000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("Cache-Control", "no-cache")
            conn.setRequestProperty("User-Agent", "Schedule10iWidget/1.0")
            val code = conn.responseCode
            if (code !in 200..299) return false
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (Parser.parse(text, myClass(c), ovr(c)) == null) return false
            prefs(c).edit()
                .putString(K_CACHE, text)
                .putLong(K_STAMP, System.currentTimeMillis())
                .apply()
            true
        } catch (_: Exception) {
            false
        } finally {
            conn?.disconnect()
        }
    }

    fun stampText(c: Context): String {
        val t = prefs(c).getLong(K_STAMP, 0L)
        if (t == 0L) return "нет данных"
        val z = java.time.Instant.ofEpochMilli(t).atZone(ZONE)
        return String.format("обновлено %02d:%02d", z.hour, z.minute)
    }
}