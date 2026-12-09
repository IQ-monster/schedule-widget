package ru.school.schedule10i

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews

object Render {

    private const val ACCENT = "#FF2EA6"

    fun renderAll(c: Context) {
        val mgr = AppWidgetManager.getInstance(c)
        mgr.getAppWidgetIds(ComponentName(c, ScheduleWidget::class.java)).forEach { render(c, mgr, it) }
    }

    private fun activityPi(c: Context): PendingIntent {
        val i = Intent(c, ConfigActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(c, 11, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun refreshPi(c: Context): PendingIntent {
        val i = Intent(c, ScheduleWidget::class.java).setAction(ScheduleWidget.ACTION_REFRESH)
        return PendingIntent.getBroadcast(c, 7, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun render(c: Context, mgr: AppWidgetManager, id: Int) {
        val v = RemoteViews(c.packageName, R.layout.widget)
        val dark = Repo.dark(c)
        val day = Repo.load(c)
        val showTeachers = Repo.teachers(c)
        val showRooms = Repo.rooms(c)
        val sep = Repo.sep(c)
        val pastMode = Repo.past(c)
        val nowMode = Repo.nowMode(c)

        val ink = if (dark) Color.parseColor("#F3EDFF") else Color.parseColor("#241A3D")
        val dim = if (dark) Color.parseColor("#B9A8DC") else Color.parseColor("#6B5A8E")
        val accent = Color.parseColor(ACCENT)
        val teachCol = if (dark) Color.parseColor("#C4B5FD") else Color.parseColor("#6D28D9")
        val g1 = if (dark) Color.parseColor("#67E8F9") else Color.parseColor("#0891B2")
        val g2 = if (dark) Color.parseColor("#FCD34D") else Color.parseColor("#A16207")
        val red = if (dark) Color.parseColor("#FF6B7A") else Color.parseColor("#E11D48")

        v.setInt(R.id.widget_root, "setBackgroundResource", if (dark) R.drawable.card_dark else R.drawable.card_light)
        v.setInt(R.id.now_box, "setBackgroundResource", if (dark) R.drawable.now_dark else R.drawable.now_light)
        v.setInt(R.id.now_bar, "setBackgroundResource", if (dark) R.drawable.now_dark else R.drawable.now_light)
        v.setInt(R.id.tag_text, "setBackgroundResource", if (dark) R.drawable.tag_dark else R.drawable.tag_light)

        v.setTextViewText(R.id.class_name, Repo.myClass(c))
        v.setTextColor(R.id.class_name, ink)
        v.setTextColor(R.id.date_text, dim)
        v.setTextColor(R.id.foot_text, dim)
        v.setTextColor(R.id.tag_text, accent)
        v.setTextColor(R.id.btn_refresh, ink)
        v.setTextColor(R.id.btn_gear, ink)
        v.setOnClickPendingIntent(R.id.btn_refresh, refreshPi(c))
        v.setOnClickPendingIntent(R.id.btn_gear, activityPi(c))
        v.setOnClickPendingIntent(R.id.widget_root, refreshPi(c))
        v.setTextViewText(R.id.foot_text, Repo.stampText(c))
        v.removeAllViews(R.id.rows_box)

        v.setViewVisibility(R.id.now_box, View.GONE)
        v.setViewVisibility(R.id.now_bar, View.GONE)

        if (day == null) {
            v.setTextViewText(R.id.date_text, "нет данных")
            v.setTextViewText(R.id.tag_text, "—")
            if (nowMode != "off") {
                v.setViewVisibility(R.id.now_bar, View.VISIBLE)
                v.setTextViewText(R.id.bar_text, "Нажми ⟳, чтобы загрузить расписание")
                v.setTextColor(R.id.bar_text, ink)
                v.setViewVisibility(R.id.bar_progress, View.GONE)
            }
            mgr.updateAppWidget(id, v)
            return
        }

        val today = Repo.now().toLocalDate()
        val target = Repo.resolveDate(c, day)
        val future = target.isAfter(today)
        val now = Repo.nowMinutes()

        v.setTextViewText(R.id.date_text, Repo.dateLabel(target))
        v.setTextViewText(R.id.tag_text, Repo.tagFor(c, target, day.weekend))

        if (day.weekend) {
            if (nowMode != "off") {
                v.setViewVisibility(R.id.now_bar, View.VISIBLE)
                v.setTextViewText(R.id.bar_text, "🎉 " + day.message.ifBlank { "Выходной — уроков нет" })
                v.setTextColor(R.id.bar_text, g2)
                v.setViewVisibility(R.id.bar_progress, View.GONE)
            }
            mgr.updateAppWidget(id, v)
            return
        }

        if (day.lessons.isEmpty() && day.lines.isNotEmpty()) {
            if (nowMode != "off") {
                v.setViewVisibility(R.id.now_bar, View.VISIBLE)
                v.setTextViewText(R.id.bar_text, day.header.ifBlank { "Расписание" })
                v.setTextColor(R.id.bar_text, ink)
                v.setViewVisibility(R.id.bar_progress, View.GONE)
            }
            day.lines.forEach { text ->
                val r = RemoteViews(c.packageName, R.layout.row)
                val isRemote = text.contains("(Д)", true) || text.contains("дистан", true)
                r.setTextViewText(R.id.row_num, "•")
                r.setTextColor(R.id.row_num, if (isRemote) Color.WHITE else ink)
                r.setInt(R.id.row_num, "setBackgroundResource", when {
                    isRemote -> R.drawable.badge_remote
                    dark -> R.drawable.badge_dark
                    else -> R.drawable.badge_light
                })
                r.setTextViewText(R.id.row_subject, text)
                r.setTextColor(R.id.row_subject, if (isRemote) red else ink)
                r.setViewVisibility(R.id.row_remote, View.GONE)
                r.setTextViewText(R.id.row_teacher, "")
                r.setTextViewText(R.id.row_meta, "")
                r.setTextViewText(R.id.row_time, "")
                r.setViewVisibility(R.id.row_chips, View.GONE)
                r.setViewVisibility(R.id.row_progress, View.GONE)
                r.setInt(R.id.row_root, "setBackgroundColor",
                    if (isRemote) Color.parseColor(if (dark) "#29FF4D5E" else "#1AFF4D5E") else Color.TRANSPARENT)
                v.addView(R.id.rows_box, r)
            }
            mgr.updateAppWidget(id, v)
            return
        }

        val lessons = day.lessons
        var curIdx = -1
        var nextIdx = -1
        if (!future) {
            for (i in lessons.indices) {
                val l = lessons[i]
                if (l.start >= 0 && l.end >= 0 && now >= l.start && now < l.end) { curIdx = i; break }
                if (l.start >= 0 && now < l.start && nextIdx < 0) nextIdx = i
            }
        } else if (lessons.isNotEmpty()) nextIdx = 0

        val focus = when {
            curIdx >= 0 -> lessons[curIdx]
            nextIdx >= 0 -> lessons[nextIdx]
            else -> null
        }
        val focusColor = if (focus != null && focus.remote) red else ink

        fun roomsOf(l: Lesson): String =
            if (l.remote) "дистант" else if (l.rooms.isNotEmpty()) "каб. " + l.rooms.joinToString(sep) else ""

        /* ---- compact single-line bar ---- */
        if (nowMode == "compact") {
            v.setViewVisibility(R.id.now_bar, View.VISIBLE)
            val txt: String
            val col: Int
            when {
                focus == null -> { txt = "Уроки закончились ✓  ·  можно отдыхать"; col = dim }
                curIdx >= 0 -> {
                    val left = focus.end - now
                    txt = "СЕЙЧАС  ·  " + focus.subject +
                          (if (showRooms && roomsOf(focus).isNotEmpty()) "  ·  " + roomsOf(focus) else "") +
                          "  ·  ещё " + left + " мин"
                    col = if (focus.remote) red else accent
                }
                future -> {
                    txt = (if (target == today.plusDays(1)) "ЗАВТРА" else Repo.weekdayUpper(target)) +
                          "  ·  1. " + focus.subject +
                          (if (showRooms && roomsOf(focus).isNotEmpty()) "  ·  " + roomsOf(focus) else "") +
                          "  ·  " + focus.time.split("-")[0]
                    col = if (focus.remote) red else accent
                }
                else -> {
                    txt = "ДАЛЕЕ  ·  " + focus.subject +
                          (if (showRooms && roomsOf(focus).isNotEmpty()) "  ·  " + roomsOf(focus) else "") +
                          "  ·  через " + (focus.start - now) + " мин"
                    col = if (focus.remote) red else accent
                }
            }
            v.setTextViewText(R.id.bar_text, txt)
            v.setTextColor(R.id.bar_text, col)
            if (curIdx >= 0 && focus != null && focus.end > focus.start) {
                v.setViewVisibility(R.id.bar_progress, View.VISIBLE)
                v.setProgressBar(R.id.bar_progress, 100,
                    ((now - focus.start) * 100 / (focus.end - focus.start)).coerceIn(0, 100), false)
            } else v.setViewVisibility(R.id.bar_progress, View.GONE)
        }

        /* ---- full block ---- */
        if (nowMode == "full") {
            v.setViewVisibility(R.id.now_box, View.VISIBLE)
            if (focus != null) {
                v.setTextViewText(R.id.now_label, when {
                    curIdx >= 0 -> "● СЕЙЧАС ИДЁТ"
                    future -> (if (target == today.plusDays(1)) "ЗАВТРА ПЕРВЫЙ УРОК" else "ПЕРВЫЙ УРОК")
                    else -> "ДАЛЕЕ"
                })
                v.setTextColor(R.id.now_label, if (focus.remote) red else if (curIdx >= 0) accent else dim)
                v.setTextViewText(R.id.now_subject, focus.subject + if (focus.remote) "  (Д)" else "")
                v.setTextColor(R.id.now_subject, focusColor)
                v.setTextViewText(R.id.now_teacher, if (showTeachers) focus.names.joinToString(" / ") else "")
                v.setTextColor(R.id.now_teacher, teachCol)
                val meta = StringBuilder()
                if (showRooms && roomsOf(focus).isNotEmpty()) meta.append(roomsOf(focus))
                if (focus.split) meta.append("  ⑂ 2 группы")
                if (meta.isNotEmpty()) meta.append("  ·  ")
                meta.append(focus.time)
                v.setTextViewText(R.id.now_meta, meta.toString())
                v.setTextColor(R.id.now_meta, if (focus.remote) red else dim)
                if (curIdx >= 0 && focus.end > focus.start) {
                    val pct = ((now - focus.start) * 100 / (focus.end - focus.start)).coerceIn(0, 100)
                    v.setViewVisibility(R.id.now_progress, View.VISIBLE)
                    v.setProgressBar(R.id.now_progress, 100, pct, false)
                    v.setTextViewText(R.id.now_count, "до перемены " + (focus.end - now) + " мин · " + pct + "%")
                    v.setTextColor(R.id.now_count, dim)
                    v.setViewVisibility(R.id.now_count, View.VISIBLE)
                } else {
                    v.setViewVisibility(R.id.now_progress, View.GONE)
                    val t2 = if (future) "начало в " + focus.time.split("-")[0]
                             else if (focus.start >= 0) "через " + (focus.start - now) + " мин" else ""
                    v.setTextViewText(R.id.now_count, t2)
                    v.setTextColor(R.id.now_count, dim)
                    v.setViewVisibility(R.id.now_count, if (t2.isEmpty()) View.GONE else View.VISIBLE)
                }
            } else {
                v.setTextViewText(R.id.now_label, "СЕГОДНЯ")
                v.setTextColor(R.id.now_label, dim)
                v.setTextViewText(R.id.now_subject, "Уроки закончились ✓")
                v.setTextColor(R.id.now_subject, ink)
                v.setTextViewText(R.id.now_teacher, "")
                v.setTextViewText(R.id.now_meta, "можно отдыхать")
                v.setTextColor(R.id.now_meta, dim)
                v.setViewVisibility(R.id.now_progress, View.GONE)
                v.setViewVisibility(R.id.now_count, View.GONE)
            }
        }

        /* ---- rows ---- */
        val minH = mgr.getAppWidgetOptions(id)?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 200) ?: 200
        if (minH < 130) {
            v.setViewVisibility(R.id.rows_box, View.GONE)
            mgr.updateAppWidget(id, v)
            return
        }
        v.setViewVisibility(R.id.rows_box, View.VISIBLE)

        lessons.forEachIndexed { i, l ->
            val past = !future && l.end >= 0 && now >= l.end
            if (past && pastMode == "hide") return@forEachIndexed

            val r = RemoteViews(c.packageName, R.layout.row)
            val isNow = i == curIdx

            r.setTextViewText(R.id.row_num, l.n.ifBlank { "•" })
            r.setInt(R.id.row_num, "setBackgroundResource", when {
                l.remote -> R.drawable.badge_remote
                isNow -> R.drawable.badge_now
                dark -> R.drawable.badge_dark
                else -> R.drawable.badge_light
            })
            r.setTextColor(R.id.row_num, if (isNow || l.remote) Color.WHITE else ink)

            r.setTextViewText(R.id.row_subject, l.subject + if (l.split) "  ⑂" else "")
            r.setTextColor(R.id.row_subject, when {
                l.remote -> red
                isNow -> accent
                else -> ink
            })

            if (l.remote) {
                r.setViewVisibility(R.id.row_remote, View.VISIBLE)
                r.setTextViewText(R.id.row_remote, "Д")
                r.setTextColor(R.id.row_remote, red)
            } else r.setViewVisibility(R.id.row_remote, View.GONE)

            r.setTextViewText(R.id.row_teacher, if (showTeachers) l.names.joinToString(" / ") else "")
            r.setTextColor(R.id.row_teacher, if (l.remote) red else if (l.split) g1 else teachCol)

            if (l.split) {
                r.setViewVisibility(R.id.row_chips, View.VISIBLE)
                r.setViewVisibility(R.id.row_meta, View.GONE)
                val a = l.groups.getOrNull(0)
                val b = l.groups.getOrNull(1)
                r.setTextViewText(R.id.chip_one, "1 · " + (a?.room ?: "") +
                    if (showTeachers && !a?.teacher.isNullOrBlank()) "  " + a!!.teacher else "")
                r.setInt(R.id.chip_one, "setBackgroundResource", if (dark) R.drawable.chip1_dark else R.drawable.chip1_light)
                r.setTextColor(R.id.chip_one, g1)
                if (b != null) {
                    r.setViewVisibility(R.id.chip_two, View.VISIBLE)
                    r.setTextViewText(R.id.chip_two, "2 · " + b.room +
                        if (showTeachers && b.teacher.isNotBlank()) "  " + b.teacher else "")
                    r.setInt(R.id.chip_two, "setBackgroundResource", if (dark) R.drawable.chip2_dark else R.drawable.chip2_light)
                    r.setTextColor(R.id.chip_two, g2)
                } else r.setViewVisibility(R.id.chip_two, View.GONE)
            } else {
                r.setViewVisibility(R.id.row_chips, View.GONE)
                val metaTxt = if (l.remote) "дистант" else if (showRooms && l.rooms.isNotEmpty()) "каб. " + l.rooms.joinToString(sep) else ""
                if (metaTxt.isNotEmpty()) {
                    r.setViewVisibility(R.id.row_meta, View.VISIBLE)
                    r.setTextViewText(R.id.row_meta, metaTxt)
                    r.setTextColor(R.id.row_meta, if (l.remote) red else dim)
                } else r.setViewVisibility(R.id.row_meta, View.GONE)
            }

            r.setTextViewText(R.id.row_time, l.time)
            r.setTextColor(R.id.row_time, if (l.remote) red else dim)

            if (isNow && l.end > l.start) {
                r.setViewVisibility(R.id.row_progress, View.VISIBLE)
                r.setProgressBar(R.id.row_progress, 100,
                    ((now - l.start) * 100 / (l.end - l.start)).coerceIn(0, 100), false)
            } else r.setViewVisibility(R.id.row_progress, View.GONE)

            r.setInt(R.id.row_root, "setBackgroundColor", when {
                l.remote -> Color.parseColor(if (dark) "#29FF4D5E" else "#1AFF4D5E")
                isNow -> Color.parseColor(if (dark) "#33FF2EA6" else "#22FF2EA6")
                l.split -> Color.parseColor(if (dark) "#1A22D3EE" else "#120891B2")
                else -> Color.TRANSPARENT
            })
            r.setFloat(R.id.row_root, "setAlpha", if (past && pastMode == "dim") 0.42f else 1f)

            v.addView(R.id.rows_box, r)
        }

        mgr.updateAppWidget(id, v)
    }
}
