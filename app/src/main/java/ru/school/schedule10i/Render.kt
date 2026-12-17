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

    private fun hex(c: Int) = String.format("#%06X", 0xFFFFFF and c)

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

    private class Pal(
        val bg: Int,
        val ink: Int,
        val muted: Int,
        val dim: Int,
        val hair: Int
    )

    private fun pal(theme: String, tone: Int): Pal {
        val light = theme != "coal"
        val t = tone / 100f
        val bg = if (light) mix("#FFFFFF", "#000000", t) else mix("#000000", "#FFFFFF", t * 0.7f)
        val ink = if (light) Color.parseColor("#000000") else Color.parseColor("#FFFFFF")
        val bgHex = hex(bg)
        val inkHex = hex(ink)
        return Pal(
            bg,
            ink,
            mix(bgHex, inkHex, 0.66f),
            mix(bgHex, inkHex, 0.45f),
            mix(bgHex, inkHex, 0.16f)
        )
    }

    private fun rb(r: Int) = when {
        r <= 3 -> 0
        r <= 12 -> 8
        else -> 18
    }

    private fun card(th: String, r: Int, sh: String): Int {
        val d = th == "coal"
        val b = rb(r)
        return when {
            sh == "soft" && b == 0 -> if (d) R.drawable.card_d0s else R.drawable.card_l0s
            sh == "soft" && b == 8 -> if (d) R.drawable.card_d8s else R.drawable.card_l8s
            sh == "soft" -> if (d) R.drawable.card_d18s else R.drawable.card_l18s
            sh == "hard" && b == 0 -> if (d) R.drawable.card_d0h else R.drawable.card_l0h
            sh == "hard" && b == 8 -> if (d) R.drawable.card_d8h else R.drawable.card_l8h
            sh == "hard" -> if (d) R.drawable.card_d18h else R.drawable.card_l18h
            b == 0 -> if (d) R.drawable.card_d0 else R.drawable.card_l0
            b == 8 -> if (d) R.drawable.card_d8 else R.drawable.card_l8
            else -> if (d) R.drawable.card_d18 else R.drawable.card_l18
        }
    }

    private fun nowBg(th: String, r: Int) = when (rb(r)) {
        0 -> if (th == "coal") R.drawable.now_d0 else R.drawable.now_l0
        8 -> if (th == "coal") R.drawable.now_d8 else R.drawable.now_l8
        else -> if (th == "coal") R.drawable.now_d18 else R.drawable.now_l18
    }

    private fun rowLayout(dens: String) = when (dens) {
        "air" -> R.layout.row_air
        "tight" -> R.layout.row_tight
        else -> R.layout.row
    }

    private fun badgeSolid(num: String) =
        if (num == "circle") R.drawable.badge_circle else R.drawable.badge_square

    private fun badgeOutline(num: String, inverted: Boolean) = when {
        num == "circle" && inverted -> R.drawable.badge_o_circle_p
        num == "circle" -> R.drawable.badge_o_circle
        inverted -> R.drawable.badge_o_square_p
        else -> R.drawable.badge_o_square
    }

    private fun sp(v: RemoteViews, id: Int, size: Float) =
        v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, size)

    fun renderAll(c: Context) {
        val m = AppWidgetManager.getInstance(c)
        val ids = m.getAppWidgetIds(ComponentName(c, ScheduleWidget::class.java))
        for (id in ids) render(c, m, id)
    }

    private fun actPi(c: Context) = PendingIntent.getActivity(
        c, 11, Intent(c, ConfigActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun refPi(c: Context) = PendingIntent.getBroadcast(
        c, 7, Intent(c, ScheduleWidget::class.java).setAction(ScheduleWidget.ACTION_REFRESH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // защита: вместо белого экрана показываем причину
    fun render(c: Context, mgr: AppWidgetManager, id: Int) {
        try {
            renderInner(c, mgr, id)
        } catch (t: Throwable) {
            try { fallback(c, mgr, id, t) } catch (ignored: Throwable) { }
        }
    }

    private fun fallback(c: Context, mgr: AppWidgetManager, id: Int, t: Throwable) {
        val v = RemoteViews(c.packageName, R.layout.widget)
        v.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.card_l0)
        v.setTextColor(R.id.class_sans, Color.BLACK)
        v.setTextViewText(R.id.class_sans, "Ошибка оформления")
        v.setViewVisibility(R.id.class_sans, View.VISIBLE)
        v.setViewVisibility(R.id.class_mono, View.GONE)
        v.setTextColor(R.id.date_text, Color.DKGRAY)
        v.setTextViewText(R.id.date_text, t.javaClass.simpleName)
        v.setViewVisibility(R.id.date_text, View.VISIBLE)
        v.setTextColor(R.id.tag_text, Color.GRAY)
        v.setTextViewText(R.id.tag_text, "СБРОС")
        v.setInt(R.id.now_bar, "setBackgroundResource", R.drawable.now_l0)
        v.setViewVisibility(R.id.now_bar, View.VISIBLE)
        v.setTextColor(R.id.bar_text, Color.BLACK)
        v.setTextViewText(R.id.bar_text, "Очисти данные приложения и нажми ⟳")
        v.setViewVisibility(R.id.bar_progress, View.GONE)
        v.setViewVisibility(R.id.now_box, View.GONE)
        v.removeAllViews(R.id.rows_box)
        v.setTextColor(R.id.foot_text, Color.GRAY)
        v.setTextViewText(R.id.foot_text, "сообщи этот текст разработчику")
        v.setTextColor(R.id.btn_refresh, Color.BLACK)
        v.setTextColor(R.id.btn_gear, Color.BLACK)
        v.setOnClickPendingIntent(R.id.btn_refresh, refPi(c))
        v.setOnClickPendingIntent(R.id.btn_gear, actPi(c))
        mgr.updateAppWidget(id, v)
    }

    private fun renderInner(c: Context, mgr: AppWidgetManager, id: Int) {
        val v = RemoteViews(c.packageName, R.layout.widget)
        val th = Repo.theme(c)
        val P = pal(th, Repo.tone(c))
        val day = Repo.load(c)
        val showT = Repo.teachers(c)
        val showR = Repo.rooms(c)
        val sep = Repo.sep(c)
        val pastMode = Repo.past(c)
        val nowMode = Repo.nowMode(c)
        val font = Repo.font(c)
        val fs = Repo.fs(c).toFloat()
        val head = Repo.head(c)
        val dens = Repo.dens(c)
        val div = Repo.div(c)
        val num = Repo.num(c)
        val tch = Repo.tch(c)
        val rem = Repo.rem(c)
        val cur = Repo.cur(c)
        val mono = font == "mono"
        val rowLay = rowLayout(dens)

        v.setInt(R.id.widget_root, "setBackgroundResource", card(th, Repo.radius(c), Repo.shadow(c)))
        v.setInt(R.id.now_bar, "setBackgroundResource", nowBg(th, Repo.radius(c)))
        v.setInt(R.id.now_box, "setBackgroundResource", nowBg(th, Repo.radius(c)))
        v.setTextColor(R.id.class_sans, P.ink)
        v.setTextColor(R.id.class_mono, P.ink)
        v.setTextColor(R.id.date_text, P.muted)
        v.setTextColor(R.id.tag_text, P.dim)
        v.setTextColor(R.id.btn_refresh, P.ink)
        v.setTextColor(R.id.btn_gear, P.ink)
        v.setTextColor(R.id.foot_text, P.dim)
        v.setOnClickPendingIntent(R.id.btn_refresh, refPi(c))
        v.setOnClickPendingIntent(R.id.btn_gear, actPi(c))
        v.setOnClickPendingIntent(R.id.widget_root, refPi(c))
        v.setTextViewText(R.id.foot_text, Repo.stampText(c))
        sp(v, R.id.class_sans, fs * 1.06f)
        sp(v, R.id.class_mono, fs * 1.06f)
        sp(v, R.id.date_text, fs * 0.76f)
        sp(v, R.id.tag_text, fs * 0.6f)
        sp(v, R.id.foot_text, fs * 0.64f)
        v.removeAllViews(R.id.rows_box)
        v.setViewVisibility(R.id.now_bar, View.GONE)
        v.setViewVisibility(R.id.now_box, View.GONE)

        if (day == null) {
            v.setTextViewText(R.id.date_text, "нет данных")
            v.setTextViewText(R.id.tag_text, "—")
            v.setViewVisibility(R.id.class_sans, View.VISIBLE)
            v.setViewVisibility(R.id.class_mono, View.GONE)
            v.setTextViewText(R.id.class_sans, Repo.myClass(c))
            v.setViewVisibility(R.id.date_text, View.VISIBLE)
            if (nowMode != "off") {
                v.setViewVisibility(R.id.now_bar, View.VISIBLE)
                v.setTextViewText(R.id.bar_text, "Нажми ⟳, чтобы загрузить расписание")
                v.setTextColor(R.id.bar_text, P.ink)
                sp(v, R.id.bar_text, fs * 0.78f)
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
        v.setTextViewText(R.id.class_sans, Repo.myClass(c))
        v.setTextViewText(R.id.class_mono, Repo.myClass(c))
        v.setViewVisibility(R.id.class_sans, if (head == "both" && !mono) View.VISIBLE else View.GONE)
        v.setViewVisibility(R.id.class_mono, if (head == "both" && mono) View.VISIBLE else View.GONE)
        v.setViewVisibility(R.id.date_text, if (head == "none") View.GONE else View.VISIBLE)

        if (day.weekend) {
            if (nowMode != "off") {
                v.setViewVisibility(R.id.now_bar, View.VISIBLE)
                v.setTextViewText(R.id.bar_text, day.message.ifBlank { "Выходной — уроков нет" })
                v.setTextColor(R.id.bar_text, P.ink)
                sp(v, R.id.bar_text, fs * 0.78f)
                v.setViewVisibility(R.id.bar_progress, View.GONE)
            }
            mgr.updateAppWidget(id, v)
            return
        }

        val lessons = day.lessons

        if (lessons.isEmpty() && day.lines.isNotEmpty()) {
            if (nowMode != "off") {
                v.setViewVisibility(R.id.now_bar, View.VISIBLE)
                v.setTextViewText(R.id.bar_text, day.header.ifBlank { "Расписание" })
                v.setTextColor(R.id.bar_text, P.ink)
                sp(v, R.id.bar_text, fs * 0.78f)
                v.setViewVisibility(R.id.bar_progress, View.GONE)
            }
            day.lines.forEach { t ->
                val r = RemoteViews(c.packageName, rowLay)
                r.setTextViewText(R.id.row_num, "•")
                r.setTextColor(R.id.row_num, P.ink)
                r.setInt(R.id.row_num, "setBackgroundResource", R.drawable.transparent)
                r.setTextViewText(R.id.row_subj_sans, t)
                r.setTextColor(R.id.row_subj_sans, P.ink)
                sp(r, R.id.row_subj_sans, fs)
                r.setViewVisibility(R.id.row_subj_sans, View.VISIBLE)
                r.setViewVisibility(R.id.row_subj_mono, View.GONE)
                r.setViewVisibility(R.id.row_teacher_right, View.GONE)
                r.setViewVisibility(R.id.row_teacher_under, View.GONE)
                r.setViewVisibility(R.id.row_remote, View.GONE)
                r.setViewVisibility(R.id.row_meta, View.GONE)
                r.setViewVisibility(R.id.row_chips, View.GONE)
                r.setTextViewText(R.id.row_time, "")
                r.setViewVisibility(R.id.row_progress, View.GONE)
                r.setViewVisibility(R.id.row_cur_bar, View.GONE)
                r.setViewVisibility(R.id.row_div_line, View.GONE)
                r.setViewVisibility(R.id.row_div_dot, View.GONE)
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
                if (l.start >= 0 && l.end >= 0 && now >= l.start && now < l.end) {
                    curIdx = i
                    break
                }
                if (l.start >= 0 && now < l.start && nextIdx < 0) nextIdx = i
            }
        } else if (lessons.isNotEmpty()) {
            nextIdx = 0
        }

        val focus: Lesson? = when {
            curIdx >= 0 -> lessons[curIdx]
            nextIdx >= 0 -> lessons[nextIdx]
            else -> null
        }

        fun roomsOf(l: Lesson): String = when {
            l.remote -> "дистант"
            l.rooms.isNotEmpty() -> "каб. " + l.rooms.joinToString(sep)
            else -> ""
        }

        if (nowMode == "bar") {
            v.setViewVisibility(R.id.now_bar, View.VISIBLE)
            val f = focus
            val txt: String
            if (f == null) {
                txt = "Уроки закончились  ·  можно отдыхать"
            } else {
                val rooms = roomsOf(f)
                val roomPart = if (showR && rooms.isNotEmpty()) "  ·  $rooms" else ""
                txt = when {
                    curIdx >= 0 -> "СЕЙЧАС  ·  " + f.subject + roomPart +
                        "  ·  ещё " + (f.end - now) + " мин"
                    future -> (if (target == today.plusDays(1)) "ЗАВТРА" else Repo.weekdayUpper(target)) +
                        "  ·  1. " + f.subject + roomPart + "  ·  " + f.time.split("-")[0]
                    else -> "ДАЛЕЕ  ·  " + f.subject + roomPart +
                        "  ·  через " + (f.start - now) + " мин"
                }
            }
            v.setTextViewText(R.id.bar_text, txt)
            v.setTextColor(R.id.bar_text, P.ink)
            sp(v, R.id.bar_text, fs * 0.78f)
            if (curIdx >= 0 && f != null && f.end > f.start) {
                v.setViewVisibility(R.id.bar_progress, View.VISIBLE)
                val pct = ((now - f.start) * 100 / (f.end - f.start)).coerceIn(0, 100)
                v.setProgressBar(R.id.bar_progress, 100, pct, false)
            } else {
                v.setViewVisibility(R.id.bar_progress, View.GONE)
            }
        }

        if (nowMode == "full") {
            v.setViewVisibility(R.id.now_box, View.VISIBLE)
            val f = focus
            if (f != null) {
                val label = when {
                    curIdx >= 0 -> "СЕЙЧАС ИДЁТ"
                    future -> if (target == today.plusDays(1)) "ПЕРВЫЙ УРОК ЗАВТРА" else "ПЕРВЫЙ УРОК"
                    else -> "ДАЛЕЕ"
                }
                v.setTextViewText(R.id.now_label, label)
                v.setTextColor(R.id.now_label, P.dim)
                sp(v, R.id.now_label, fs * 0.58f)

                v.setTextViewText(R.id.now_subj_sans, f.subject)
                v.setTextViewText(R.id.now_subj_mono, f.subject)
                v.setTextColor(R.id.now_subj_sans, P.ink)
                v.setTextColor(R.id.now_subj_mono, P.ink)
                sp(v, R.id.now_subj_sans, fs * 1.28f)
                sp(v, R.id.now_subj_mono, fs * 1.28f)
                v.setViewVisibility(R.id.now_subj_sans, if (!mono) View.VISIBLE else View.GONE)
                v.setViewVisibility(R.id.now_subj_mono, if (mono) View.VISIBLE else View.GONE)

                v.setTextViewText(R.id.now_teacher, if (showT) f.names.joinToString(" / ") else "")
                v.setTextColor(R.id.now_teacher, P.muted)
                sp(v, R.id.now_teacher, fs * 0.74f)

                val meta = StringBuilder()
                val rooms = roomsOf(f)
                if (showR && rooms.isNotEmpty()) meta.append(rooms)
                if (f.split) meta.append("  ·  2 группы")
                if (meta.isNotEmpty()) meta.append("  ·  ")
                meta.append(f.time)
                v.setTextViewText(R.id.now_meta, meta.toString())
                v.setTextColor(R.id.now_meta, P.muted)
                sp(v, R.id.now_meta, fs * 0.72f)

                if (curIdx >= 0 && f.end > f.start) {
                    val pct = ((now - f.start) * 100 / (f.end - f.start)).coerceIn(0, 100)
                    v.setViewVisibility(R.id.now_progress, View.VISIBLE)
                    v.setProgressBar(R.id.now_progress, 100, pct, false)
                    v.setTextViewText(R.id.now_count, "до перемены " + (f.end - now) + " мин · " + pct + "%")
                    v.setTextColor(R.id.now_count, P.dim)
                    sp(v, R.id.now_count, fs * 0.66f)
                    v.setViewVisibility(R.id.now_count, View.VISIBLE)
                } else {
                    v.setViewVisibility(R.id.now_progress, View.GONE)
                    val t2 = when {
                        future -> "начало в " + f.time.split("-")[0]
                        f.start >= 0 -> "через " + (f.start - now) + " мин"
                        else -> ""
                    }
                    v.setTextViewText(R.id.now_count, t2)
                    v.setTextColor(R.id.now_count, P.dim)
                    sp(v, R.id.now_count, fs * 0.66f)
                    v.setViewVisibility(R.id.now_count, if (t2.isEmpty()) View.GONE else View.VISIBLE)
                }
            } else {
                v.setTextViewText(R.id.now_label, "СЕГОДНЯ")
                v.setTextColor(R.id.now_label, P.dim)
                sp(v, R.id.now_label, fs * 0.58f)
                v.setTextViewText(R.id.now_subj_sans, "Уроки закончились")
                v.setTextViewText(R.id.now_subj_mono, "Уроки закончились")
                v.setTextColor(R.id.now_subj_sans, P.ink)
                v.setTextColor(R.id.now_subj_mono, P.ink)
                sp(v, R.id.now_subj_sans, fs * 1.2f)
                sp(v, R.id.now_subj_mono, fs * 1.2f)
                v.setViewVisibility(R.id.now_subj_sans, if (!mono) View.VISIBLE else View.GONE)
                v.setViewVisibility(R.id.now_subj_mono, if (mono) View.VISIBLE else View.GONE)
                v.setTextViewText(R.id.now_teacher, "")
                v.setTextViewText(R.id.now_meta, "можно отдыхать")
                v.setTextColor(R.id.now_meta, P.dim)
                sp(v, R.id.now_meta, fs * 0.72f)
                v.setViewVisibility(R.id.now_progress, View.GONE)
                v.setViewVisibility(R.id.now_count, View.GONE)
            }
        }

        val minH = mgr.getAppWidgetOptions(id)
            ?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 200) ?: 200
        if (minH < 130) {
            v.setViewVisibility(R.id.rows_box, View.GONE)
            mgr.updateAppWidget(id, v)
            return
        }
        v.setViewVisibility(R.id.rows_box, View.VISIBLE)

        lessons.forEachIndexed { i, l ->
            val past = !future && l.end >= 0 && now >= l.end
            if (past && pastMode == "hide") return@forEachIndexed

            val r = RemoteViews(c.packageName, rowLay)
            val isNow = i == curIdx
            val inverted = isNow && cur == "invert"
            val baseFg = if (inverted) P.bg else P.ink
            val baseBg = if (inverted) P.ink else P.bg
            val fade = past && pastMode == "dim"
            fun soft(color: Int) = if (fade) mix(hex(color), hex(baseBg), 0.55f) else color

            val fg = soft(baseFg)
            val fgM = soft(if (inverted) mix(hex(P.bg), hex(P.ink), 0.7f) else P.muted)
            val fgD = soft(if (inverted) mix(hex(P.bg), hex(P.ink), 0.5f) else P.dim)

            r.setInt(R.id.row_root, "setBackgroundColor", if (inverted) P.ink else Color.TRANSPARENT)
            val showBar = (isNow && cur == "bar") || (l.remote && rem == "stripe")
            r.setViewVisibility(R.id.row_cur_bar, if (showBar) View.VISIBLE else View.GONE)
            if (showBar) r.setInt(R.id.row_cur_bar, "setBackgroundColor", fg)

            r.setTextViewText(R.id.row_num, l.n.ifBlank { "•" })
            sp(r, R.id.row_num, fs * 0.82f)
            when (num) {
                "bare" -> {
                    r.setInt(R.id.row_num, "setBackgroundResource", R.drawable.transparent)
                    r.setTextColor(R.id.row_num, fgM)
                }
                "outline" -> {
                    r.setInt(R.id.row_num, "setBackgroundResource", badgeOutline("square", inverted))
                    r.setTextColor(R.id.row_num, fg)
                }
                else -> {
                    val solid = (l.remote && rem == "invert") || (isNow && cur != "invert")
                    if (solid) {
                        r.setInt(R.id.row_num, "setBackgroundResource", badgeSolid(num))
                        r.setTextColor(R.id.row_num, if (inverted) P.ink else P.bg)
                    } else {
                        r.setInt(R.id.row_num, "setBackgroundResource", badgeOutline(num, inverted))
                        r.setTextColor(R.id.row_num, fg)
                    }
                }
            }

            val subj = l.subject + if (l.split) "  ⑂" else ""
            r.setTextViewText(R.id.row_subj_sans, subj)
            r.setTextViewText(R.id.row_subj_mono, subj)
            r.setTextColor(R.id.row_subj_sans, fg)
            r.setTextColor(R.id.row_subj_mono, fg)
            sp(r, R.id.row_subj_sans, fs)
            sp(r, R.id.row_subj_mono, fs)
            r.setViewVisibility(R.id.row_subj_sans, if (!mono) View.VISIBLE else View.GONE)
            r.setViewVisibility(R.id.row_subj_mono, if (mono) View.VISIBLE else View.GONE)

            val tStr = if (showT) l.names.joinToString(" / ") else ""
            r.setTextViewText(R.id.row_teacher_right, tStr)
            r.setTextColor(R.id.row_teacher_right, fgM)
            sp(r, R.id.row_teacher_right, fs * 0.72f)
            r.setViewVisibility(R.id.row_teacher_right,
                if (tch == "right" && tStr.isNotEmpty()) View.VISIBLE else View.GONE)
            r.setTextViewText(R.id.row_teacher_under, tStr)
            r.setTextColor(R.id.row_teacher_under, fgM)
            sp(r, R.id.row_teacher_under, fs * 0.72f)
            r.setViewVisibility(R.id.row_teacher_under,
                if (tch == "under" && tStr.isNotEmpty()) View.VISIBLE else View.GONE)

            if (l.remote) {
                r.setViewVisibility(R.id.row_remote, View.VISIBLE)
                r.setTextViewText(R.id.row_remote, "Д")
                sp(r, R.id.row_remote, fs * 0.6f)
                if (rem == "outline") {
                    r.setInt(R.id.row_remote, "setBackgroundResource",
                        if (inverted) R.drawable.chip_o_p else R.drawable.chip_o)
                    r.setTextColor(R.id.row_remote, fg)
                } else {
                    r.setInt(R.id.row_remote, "setBackgroundResource",
                        if (inverted) R.drawable.chip_s_p else R.drawable.chip_s)
                    r.setTextColor(R.id.row_remote, if (inverted) P.ink else P.bg)
                }
            } else {
                r.setViewVisibility(R.id.row_remote, View.GONE)
            }

            val metaTxt = when {
                l.remote -> "ДИСТАНТ"
                showR && l.rooms.size == 1 -> "каб. " + l.rooms[0]
                else -> ""
            }
            if (metaTxt.isNotEmpty()) {
                r.setViewVisibility(R.id.row_meta, View.VISIBLE)
                r.setTextViewText(R.id.row_meta, metaTxt)
                r.setTextColor(R.id.row_meta, fgM)
                sp(r, R.id.row_meta, fs * 0.7f)
            } else {
                r.setViewVisibility(R.id.row_meta, View.GONE)
            }

            if (l.split) {
                r.setViewVisibility(R.id.row_chips, View.VISIBLE)
                r.setTextViewText(R.id.chip_one, "1 · " + (l.rooms.getOrNull(0) ?: ""))
                r.setTextViewText(R.id.chip_two, "2 · " + (l.rooms.getOrNull(1) ?: ""))
                sp(r, R.id.chip_one, fs * 0.64f)
                sp(r, R.id.chip_two, fs * 0.64f)
                val chipBg = if (inverted) R.drawable.chip_o_p else R.drawable.chip_o
                r.setInt(R.id.chip_one, "setBackgroundResource", chipBg)
                r.setInt(R.id.chip_two, "setBackgroundResource", chipBg)
                r.setTextColor(R.id.chip_one, fg)
                r.setTextColor(R.id.chip_two, fg)
            } else {
                r.setViewVisibility(R.id.row_chips, View.GONE)
            }

            r.setTextViewText(R.id.row_time, l.time)
            r.setTextColor(R.id.row_time, fgD)
            sp(r, R.id.row_time, fs * 0.72f)

            if (isNow && l.end > l.start) {
                r.setViewVisibility(R.id.row_progress, View.VISIBLE)
                val pct = ((now - l.start) * 100 / (l.end - l.start)).coerceIn(0, 100)
                r.setProgressBar(R.id.row_progress, 100, pct, false)
            } else {
                r.setViewVisibility(R.id.row_progress, View.GONE)
            }

            val last = i == lessons.lastIndex
            r.setViewVisibility(R.id.row_div_line, if (div == "line" && !last) View.VISIBLE else View.GONE)
            r.setViewVisibility(R.id.row_div_dot, if (div == "dot" && !last) View.VISIBLE else View.GONE)
            if (div == "line") r.setInt(R.id.row_div_line, "setBackgroundColor", P.hair)

            v.addView(R.id.rows_box, r)
        }

        mgr.updateAppWidget(id, v)
    }
}
