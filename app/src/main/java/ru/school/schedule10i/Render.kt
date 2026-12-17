package ru.school.schedule10i

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews

object Render {

    private const val ACCENT = "#E93CC0"
    private const val CORAL = "#FF6B8A"
    private const val PERI = "#8E9BF5"

    private fun hex(c: Int): String = String.format("#%06X", 0xFFFFFF and c)

    private fun mix(a: String, b: String, t: Float): Int {
        val ca = Color.parseColor(a)
        val cb = Color.parseColor(b)
        fun ch(sh: Int): Int {
            val x = (ca shr sh) and 0xFF
            val y = (cb shr sh) and 0xFF
            return Math.round(x + (y - x) * t)
        }
        return Color.rgb(ch(16), ch(8), ch(0))
    }

    private class Ink(val main: Int, val quiet: Int, val hair: Int, val fadeTo: String)

    private fun inkFor(tint: String): Ink {
        return if (tint == "light") {
            Ink(
                Color.parseColor("#2A0A33"),
                Color.parseColor("#AD2A0A33"),
                Color.parseColor("#242A0A33"),
                "#FFFFFF"
            )
        } else {
            Ink(
                Color.parseColor("#F7EEFF"),
                Color.parseColor("#C2FFFFFF"),
                Color.parseColor("#24FFFFFF"),
                "#2A0A33"
            )
        }
    }

    private fun glassRes(tint: String): Int = when (tint) {
        "light" -> R.drawable.glass_light
        "violet" -> R.drawable.glass_violet
        "magenta" -> R.drawable.glass_magenta
        else -> R.drawable.glass_dark
    }

    private fun numRes(style: String): Int = when (style) {
        "circle" -> R.drawable.num_soft_circle
        "grad" -> R.drawable.num_grad
        "bare" -> R.drawable.transparent
        else -> R.drawable.num_soft
    }

    private fun sp(v: RemoteViews, id: Int, size: Float) {
        v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, size)
    }

    fun renderAll(c: Context) {
        val m = AppWidgetManager.getInstance(c)
        val ids = m.getAppWidgetIds(ComponentName(c, ScheduleWidget::class.java))
        for (id in ids) render(c, m, id)
    }

    private fun actPi(c: Context): PendingIntent = PendingIntent.getActivity(
        c, 11, Intent(c, ConfigActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun refPi(c: Context): PendingIntent = PendingIntent.getBroadcast(
        c, 7, Intent(c, ScheduleWidget::class.java).setAction(ScheduleWidget.ACTION_REFRESH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun render(c: Context, mgr: AppWidgetManager, id: Int) {
        try {
            renderInner(c, mgr, id)
        } catch (t: Throwable) {
            try {
                fallback(c, mgr, id, t)
            } catch (ignored: Throwable) {
            }
        }
    }

    private fun fallback(c: Context, mgr: AppWidgetManager, id: Int, t: Throwable) {
        val v = RemoteViews(c.packageName, R.layout.widget)
        v.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.glass_dark)
        v.setTextColor(R.id.class_name, Color.parseColor("#F7EEFF"))
        v.setTextViewText(R.id.class_name, "Ошибка оформления")
        v.setTextColor(R.id.tag_text, Color.WHITE)
        v.setTextViewText(R.id.tag_text, "СБРОС")
        v.setTextColor(R.id.date_text, Color.parseColor("#C2FFFFFF"))
        v.setTextViewText(R.id.date_text, t.javaClass.simpleName)
        v.setViewVisibility(R.id.now_bar, View.VISIBLE)
        v.setTextColor(R.id.now_bar, Color.parseColor("#F7EEFF"))
        v.setTextViewText(R.id.now_bar, "Очисти данные приложения и нажми ⟳")
        v.removeAllViews(R.id.rows_box)
        v.setTextColor(R.id.foot_text, Color.parseColor("#C2FFFFFF"))
        v.setTextViewText(R.id.foot_text, "пришли этот текст разработчику")
        v.setOnClickPendingIntent(R.id.btn_refresh, refPi(c))
        v.setOnClickPendingIntent(R.id.btn_gear, actPi(c))
        mgr.updateAppWidget(id, v)
    }

    private fun renderInner(c: Context, mgr: AppWidgetManager, id: Int) {
        val v = RemoteViews(c.packageName, R.layout.widget)
        val tint = Repo.tint(c)
        val ink = inkFor(tint)
        val fs = Repo.fs(c).toFloat()
        val tchMode = Repo.tch(c)
        val showRooms = Repo.rooms(c)
        val sep = Repo.sep(c)
        val numStyle = Repo.numStyle(c)
        val divStyle = Repo.div(c)
        val curStyle = Repo.cur(c)
        val dimPast = Repo.dimPast(c)
        val nowMode = Repo.nowMode(c)
        val day = Repo.load(c)

        val accent = Color.parseColor(ACCENT)
        val coral = Color.parseColor(CORAL)
        val peri = Color.parseColor(PERI)
        val onCoral = Color.parseColor("#3A0A18")

        v.setInt(R.id.widget_root, "setBackgroundResource", glassRes(tint))
        v.setTextColor(R.id.class_name, ink.main)
        v.setTextViewText(R.id.class_name, Repo.myClass(c))
        v.setTextColor(R.id.tag_text, Color.WHITE)
        v.setTextColor(R.id.btn_refresh, ink.main)
        v.setTextColor(R.id.btn_gear, ink.main)
        v.setTextColor(R.id.date_text, ink.quiet)
        v.setTextColor(R.id.foot_text, ink.quiet)
        v.setTextViewText(R.id.foot_text, Repo.stampText(c))
        v.setOnClickPendingIntent(R.id.btn_refresh, refPi(c))
        v.setOnClickPendingIntent(R.id.btn_gear, actPi(c))
        v.setOnClickPendingIntent(R.id.widget_root, refPi(c))
        sp(v, R.id.class_name, fs * 1.06f)
        sp(v, R.id.tag_text, fs * 0.6f)
        sp(v, R.id.date_text, fs * 0.76f)
        sp(v, R.id.foot_text, fs * 0.64f)
        v.removeAllViews(R.id.rows_box)
        v.setViewVisibility(R.id.now_bar, View.GONE)

        if (day == null) {
            v.setTextViewText(R.id.date_text, "нет данных")
            v.setTextViewText(R.id.tag_text, "—")
            v.setViewVisibility(R.id.now_bar, View.VISIBLE)
            v.setTextColor(R.id.now_bar, ink.main)
            v.setTextViewText(R.id.now_bar, "Нажми ⟳, чтобы загрузить расписание")
            sp(v, R.id.now_bar, fs * 0.78f)
            mgr.updateAppWidget(id, v)
            return
        }

        val today = Repo.now().toLocalDate()
        val target = Repo.resolveDate(c, day)
        val future = target.isAfter(today)
        val nowMin = Repo.nowMinutes()

        v.setTextViewText(R.id.date_text, Repo.dateLabel(target))
        v.setTextViewText(R.id.tag_text, Repo.tagFor(target, day.weekend))

        if (day.weekend) {
            v.setViewVisibility(R.id.now_bar, View.VISIBLE)
            v.setTextColor(R.id.now_bar, ink.main)
            v.setTextViewText(R.id.now_bar, day.message.ifBlank { "Выходной — уроков нет" })
            sp(v, R.id.now_bar, fs * 0.82f)
            mgr.updateAppWidget(id, v)
            return
        }

        val lessons = day.lessons

        if (lessons.isEmpty() && day.lines.isNotEmpty()) {
            if (nowMode == "bar") {
                v.setViewVisibility(R.id.now_bar, View.VISIBLE)
                v.setTextColor(R.id.now_bar, ink.main)
                v.setTextViewText(R.id.now_bar, day.header.ifBlank { "Расписание" })
                sp(v, R.id.now_bar, fs * 0.78f)
            }
            for (text in day.lines) {
                val r = RemoteViews(c.packageName, R.layout.row)
                r.setInt(R.id.row_root, "setBackgroundResource", R.drawable.transparent)
                r.setViewVisibility(R.id.row_cur_bar, View.GONE)
                r.setTextViewText(R.id.row_num, "•")
                r.setTextColor(R.id.row_num, ink.quiet)
                r.setInt(R.id.row_num, "setBackgroundResource", R.drawable.transparent)
                r.setTextViewText(R.id.row_subject, text)
                r.setTextColor(R.id.row_subject, ink.main)
                sp(r, R.id.row_subject, fs)
                r.setViewVisibility(R.id.row_remote, View.GONE)
                r.setViewVisibility(R.id.row_teacher_right, View.GONE)
                r.setViewVisibility(R.id.row_teacher_under, View.GONE)
                r.setViewVisibility(R.id.row_meta, View.GONE)
                r.setViewVisibility(R.id.row_chips, View.GONE)
                r.setTextViewText(R.id.row_time, "")
                r.setViewVisibility(R.id.row_div, View.GONE)
                v.addView(R.id.rows_box, r)
            }
            mgr.updateAppWidget(id, v)
            return
        }

        var curIdx = -1
        var nextIdx = -1
        if (!future) {
            for (i in lessons.indices) {
                val l = lessons[i]
                if (l.start >= 0 && l.end >= 0 && nowMin >= l.start && nowMin < l.end) {
                    curIdx = i
                    break
                }
                if (l.start >= 0 && nowMin < l.start && nextIdx < 0) nextIdx = i
            }
        } else if (lessons.isNotEmpty()) {
            nextIdx = 0
        }

        val focus: Lesson? = when {
            curIdx >= 0 -> lessons[curIdx]
            nextIdx >= 0 -> lessons[nextIdx]
            else -> null
        }

        if (nowMode == "bar") {
            v.setViewVisibility(R.id.now_bar, View.VISIBLE)
            v.setTextColor(R.id.now_bar, ink.main)
            sp(v, R.id.now_bar, fs * 0.78f)
            val f = focus
            if (f == null) {
                v.setTextViewText(R.id.now_bar, "Уроки закончились · можно отдыхать")
            } else {
                val rooms = if (f.remote) "дистант" else if (f.rooms.isNotEmpty()) "каб. " + f.rooms.joinToString(sep) else ""
                val part = if (rooms.isNotEmpty()) "  ·  " + rooms else ""
                val label = when {
                    curIdx >= 0 -> "СЕЙЧАС  ·  " + f.subject + part + "  ·  ещё " + (f.end - nowMin) + " мин"
                    future -> "ЗАВТРА  ·  1. " + f.subject + part + "  ·  " + f.time.split("-")[0]
                    else -> "ДАЛЕЕ  ·  " + f.subject + part + "  ·  через " + (f.start - nowMin) + " мин"
                }
                v.setTextViewText(R.id.now_bar, label)
            }
        }

        val minH = mgr.getAppWidgetOptions(id)?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 200) ?: 200
        if (minH < 110) {
            v.setViewVisibility(R.id.rows_box, View.GONE)
            mgr.updateAppWidget(id, v)
            return
        }
        v.setViewVisibility(R.id.rows_box, View.VISIBLE)

        lessons.forEachIndexed { i, l ->
            val isNow = i == curIdx
            val isPast = !future && l.end >= 0 && nowMin >= l.end
            val faded = isPast && dimPast

            val r = RemoteViews(c.packageName, R.layout.row)

            val bgRes = when {
                l.remote -> R.drawable.row_coral
                isNow && curStyle == "glow" -> R.drawable.row_glow
                else -> R.drawable.transparent
            }
            r.setInt(R.id.row_root, "setBackgroundResource", bgRes)

            val showBar = (isNow && curStyle == "bar") || l.remote
            r.setViewVisibility(R.id.row_cur_bar, if (showBar) View.VISIBLE else View.GONE)
            if (showBar) {
                r.setInt(R.id.row_cur_bar, "setBackgroundResource",
                    if (l.remote) R.drawable.bar_coral else R.drawable.bar_accent)
            }

            val mainCol = if (faded) {
                mix(hex(if (l.remote) coral else if (isNow && curStyle == "color") accent else ink.main), ink.fadeTo, 0.5f)
            } else {
                if (l.remote) coral else if (isNow && curStyle == "color") accent else ink.main
            }
            val quietCol = if (faded) {
                mix(hex(if (l.remote) coral else ink.quiet), ink.fadeTo, 0.5f)
            } else {
                if (l.remote) coral else ink.quiet
            }

            r.setTextViewText(R.id.row_num, l.n.ifBlank { "•" })
            sp(r, R.id.row_num, fs * 0.82f)
            if (l.remote) {
                r.setInt(R.id.row_num, "setBackgroundResource", R.drawable.chip_coral)
                r.setTextColor(R.id.row_num, onCoral)
            } else {
                r.setInt(R.id.row_num, "setBackgroundResource", numRes(numStyle))
                val nc = when (numStyle) {
                    "grad" -> Color.WHITE
                    "bare" -> quietCol
                    else -> mainCol
                }
                r.setTextColor(R.id.row_num, nc)
            }

            r.setTextViewText(R.id.row_subject, l.subject + if (l.split) "  ⑂" else "")
            r.setTextColor(R.id.row_subject, mainCol)
            sp(r, R.id.row_subject, fs)

            val tStr = l.names.joinToString(" / ")
            r.setTextViewText(R.id.row_teacher_right, tStr)
            r.setTextColor(R.id.row_teacher_right, quietCol)
            sp(r, R.id.row_teacher_right, fs * 0.72f)
            r.setViewVisibility(R.id.row_teacher_right,
                if (tchMode == "right" && tStr.isNotEmpty()) View.VISIBLE else View.GONE)
            r.setTextViewText(R.id.row_teacher_under, tStr)
            r.setTextColor(R.id.row_teacher_under, quietCol)
            sp(r, R.id.row_teacher_under, fs * 0.72f)
            r.setViewVisibility(R.id.row_teacher_under,
                if (tchMode == "under" && tStr.isNotEmpty()) View.VISIBLE else View.GONE)

            r.setViewVisibility(R.id.row_remote, if (l.remote) View.VISIBLE else View.GONE)
            if (l.remote) sp(r, R.id.row_remote, fs * 0.6f)

            val metaTxt = when {
                l.remote -> "дистант"
                showRooms && l.rooms.size == 1 -> "каб. " + l.rooms[0]
                else -> ""
            }
            if (metaTxt.isNotEmpty()) {
                r.setViewVisibility(R.id.row_meta, View.VISIBLE)
                r.setTextViewText(R.id.row_meta, metaTxt)
                r.setTextColor(R.id.row_meta, quietCol)
                sp(r, R.id.row_meta, fs * 0.7f)
            } else {
                r.setViewVisibility(R.id.row_meta, View.GONE)
            }

            if (l.split) {
                r.setViewVisibility(R.id.row_chips, View.VISIBLE)
                r.setTextViewText(R.id.chip_one, "1 · " + (l.rooms.getOrNull(0) ?: ""))
                r.setTextViewText(R.id.chip_two, "2 · " + (l.rooms.getOrNull(1) ?: ""))
                r.setTextColor(R.id.chip_one, if (faded) mix(PERI, ink.fadeTo, 0.5f) else peri)
                r.setTextColor(R.id.chip_two, if (faded) mix(ACCENT, ink.fadeTo, 0.5f) else accent)
                sp(r, R.id.chip_one, fs * 0.62f)
                sp(r, R.id.chip_two, fs * 0.62f)
            } else {
                r.setViewVisibility(R.id.row_chips, View.GONE)
            }

            r.setTextViewText(R.id.row_time, l.time)
            r.setTextColor(R.id.row_time, quietCol)
            sp(r, R.id.row_time, fs * 0.72f)

            val showDiv = divStyle == "line" && i != lessons.lastIndex
            r.setViewVisibility(R.id.row_div, if (showDiv) View.VISIBLE else View.GONE)
            if (showDiv) r.setInt(R.id.row_div, "setBackgroundColor", ink.hair)

            v.addView(R.id.rows_box, r)
        }

        mgr.updateAppWidget(id, v)
    }
}
