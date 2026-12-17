package ru.school.schedule10i

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import android.widget.RemoteViews

class ConfigActivity : Activity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_config)

        widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // сразу подтверждаем создание, чтобы лаунчер никогда не держал заглушку
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        } else {
            setResult(RESULT_OK)
        }

        val p = Repo.prefs(this)

        fun strSpinner(id: Int, key: String, keys: List<String>, labels: List<String>, cur: String) {
            val s = findViewById<Spinner>(id)
            s.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
            s.setSelection(keys.indexOf(cur).coerceAtLeast(0))
            s.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(a: AdapterView<*>?, v: View?, pos: Int, id2: Long) {
                    p.edit().putString(key, keys[pos]).apply()
                    Render.renderAll(this@ConfigActivity)
                }
                override fun onNothingSelected(a: AdapterView<*>?) {}
            }
        }

        fun intSpinner(id: Int, key: String, keys: List<Int>, labels: List<String>, cur: Int) {
            val s = findViewById<Spinner>(id)
            s.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
            s.setSelection(keys.indexOf(cur).coerceAtLeast(0))
            s.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(a: AdapterView<*>?, v: View?, pos: Int, id2: Long) {
                    p.edit().putInt(key, keys[pos]).apply()
                    Render.renderAll(this@ConfigActivity)
                }
                override fun onNothingSelected(a: AdapterView<*>?) {}
            }
        }

        strSpinner(R.id.cfg_theme, Repo.K_THEME, listOf("paper", "coal"),
            listOf("Бумага — чёрное на белом", "Уголь — белое на чёрном"), Repo.theme(this))
        intSpinner(R.id.cfg_radius, Repo.K_RADIUS, listOf(0, 8, 18),
            listOf("Острые углы", "Скруглённые", "Круглые"), Repo.radius(this))
        strSpinner(R.id.cfg_shadow, Repo.K_SHADOW, listOf("none", "soft", "hard"),
            listOf("Без тени", "Мягкая тень", "Жёсткая тень"), Repo.shadow(this))
        strSpinner(R.id.cfg_font, Repo.K_FONT, listOf("grotesk", "mono", "mix"),
            listOf("Гротеск", "Моноширинный", "Микс"), Repo.font(this))
        strSpinner(R.id.cfg_head, Repo.K_HEAD, listOf("both", "date", "none"),
            listOf("Класс + дата", "Только дата", "Без заголовка"), Repo.head(this))
        strSpinner(R.id.cfg_dens, Repo.K_DENS, listOf("air", "norm", "tight"),
            listOf("Воздух", "Норма", "Плотно"), Repo.dens(this))
        strSpinner(R.id.cfg_div, Repo.K_DIV, listOf("none", "line", "dot"),
            listOf("Без разделителей", "Линии", "Точки"), Repo.div(this))
        strSpinner(R.id.cfg_num, Repo.K_NUM, listOf("square", "circle", "outline", "bare"),
            listOf("Квадрат", "Круг", "Контур", "Просто цифра"), Repo.num(this))
        strSpinner(R.id.cfg_now, Repo.K_NOWMODE, listOf("bar", "full", "off"),
            listOf("Одна строка", "Полный блок", "Скрыть"), Repo.nowMode(this))
        strSpinner(R.id.cfg_tch, Repo.K_TCH, listOf("right", "under", "off"),
            listOf("Справа от урока", "Под уроком", "Скрыть"), Repo.tch(this))
        strSpinner(R.id.cfg_past, Repo.K_PAST, listOf("dim", "hide", "all"),
            listOf("Приглушать", "Скрывать", "Показывать все"), Repo.past(this))
        strSpinner(R.id.cfg_rem, Repo.K_REM, listOf("invert", "outline", "stripe"),
            listOf("Инверсия", "Контур", "Полоса"), Repo.rem(this))
        strSpinner(R.id.cfg_cur, Repo.K_CUR, listOf("bar", "invert", "bold"),
            listOf("Полоса слева", "Инверсия строки", "Жирный"), Repo.cur(this))

        val fsBar = findViewById<SeekBar>(R.id.cfg_fs)
        val fsVal = findViewById<TextView>(R.id.cfg_fs_val)
        fsBar.max = 8
        fsBar.progress = Repo.fs(this) - 12
        fsVal.text = Repo.fs(this).toString()
        fsBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, v: Int, u: Boolean) {
                fsVal.text = (v + 12).toString()
                p.edit().putInt(Repo.K_FS, v + 12).apply()
                Render.renderAll(this@ConfigActivity)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        val toneBar = findViewById<SeekBar>(R.id.cfg_tone)
        val toneVal = findViewById<TextView>(R.id.cfg_tone_val)
        toneBar.max = 10
        toneBar.progress = Repo.tone(this)
        toneVal.text = Repo.tone(this).toString() + "%"
        toneBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, v: Int, u: Boolean) {
                toneVal.text = v.toString() + "%"
                p.edit().putInt(Repo.K_TONE, v).apply()
                Render.renderAll(this@ConfigActivity)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        val roomsSw = findViewById<Switch>(R.id.cfg_rooms)
        roomsSw.isChecked = Repo.rooms(this)
        roomsSw.setOnCheckedChangeListener { _, v ->
            p.edit().putBoolean(Repo.K_ROOMS, v).apply(); Render.renderAll(this)
        }
        val tchSw = findViewById<Switch>(R.id.cfg_teachers)
        tchSw.isChecked = Repo.teachers(this)
        tchSw.setOnCheckedChangeListener { _, v ->
            p.edit().putBoolean(Repo.K_TEACHERS, v).apply(); Render.renderAll(this)
        }

        val url = findViewById<EditText>(R.id.cfg_url); url.setText(Repo.url(this))
        val cls = findViewById<EditText>(R.id.cfg_class); cls.setText(Repo.myClass(this))
        val ovr = findViewById<EditText>(R.id.cfg_ovr); ovr.setText(Repo.ovr(this))

        val hour = findViewById<SeekBar>(R.id.cfg_hour)
        val hourVal = findViewById<TextView>(R.id.cfg_hour_val)
        hour.max = 10
        hour.progress = Repo.switchHour(this) - 12
        hourVal.text = Repo.switchHour(this).toString() + ":00"
        hour.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, v: Int, u: Boolean) {
                hourVal.text = (v + 12).toString() + ":00"
                p.edit().putInt(Repo.K_SWITCH, v + 12).apply()
                AlarmReceiver.arm(this@ConfigActivity)
                Render.renderAll(this@ConfigActivity)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        val status = findViewById<TextView>(R.id.cfg_status)
        status.text = Repo.stampText(this)

        val report = findViewById<TextView>(R.id.cfg_report)
        findViewById<Button>(R.id.cfg_test).setOnClickListener { selfTest(report) }

        fun preset(vals: Map<String, Any>) {
            val e = p.edit()
            vals.forEach { (k, value) ->
                when (value) {
                    is Int -> e.putInt(k, value)
                    is Boolean -> e.putBoolean(k, value)
                    else -> e.putString(k, value.toString())
                }
            }
            e.apply()
            Render.renderAll(this)
            toast("Пресет применён")
            recreate()
        }

        findViewById<Button>(R.id.pre_swiss).setOnClickListener {
            preset(mapOf(Repo.K_THEME to "paper", Repo.K_RADIUS to 0, Repo.K_SHADOW to "none",
                Repo.K_FONT to "grotesk", Repo.K_HEAD to "both", Repo.K_DENS to "air",
                Repo.K_DIV to "none", Repo.K_NUM to "bare", Repo.K_NOWMODE to "bar",
                Repo.K_TCH to "right", Repo.K_PAST to "dim", Repo.K_REM to "invert", Repo.K_CUR to "bar"))
        }
        findViewById<Button>(R.id.pre_news).setOnClickListener {
            preset(mapOf(Repo.K_THEME to "paper", Repo.K_RADIUS to 0, Repo.K_SHADOW to "none",
                Repo.K_FONT to "mix", Repo.K_HEAD to "both", Repo.K_DENS to "norm",
                Repo.K_DIV to "line", Repo.K_NUM to "outline", Repo.K_NOWMODE to "bar",
                Repo.K_TCH to "right", Repo.K_PAST to "dim", Repo.K_REM to "outline", Repo.K_CUR to "bold"))
        }
        findViewById<Button>(R.id.pre_term).setOnClickListener {
            preset(mapOf(Repo.K_THEME to "coal", Repo.K_RADIUS to 0, Repo.K_SHADOW to "hard",
                Repo.K_FONT to "mono", Repo.K_HEAD to "both", Repo.K_DENS to "tight",
                Repo.K_DIV to "dot", Repo.K_NUM to "square", Repo.K_NOWMODE to "bar",
                Repo.K_TCH to "right", Repo.K_PAST to "dim", Repo.K_REM to "invert", Repo.K_CUR to "invert"))
        }
        findViewById<Button>(R.id.pre_soft).setOnClickListener {
            preset(mapOf(Repo.K_THEME to "paper", Repo.K_RADIUS to 18, Repo.K_SHADOW to "soft",
                Repo.K_FONT to "grotesk", Repo.K_HEAD to "both", Repo.K_DENS to "norm",
                Repo.K_DIV to "none", Repo.K_NUM to "circle", Repo.K_NOWMODE to "full",
                Repo.K_TCH to "under", Repo.K_PAST to "dim", Repo.K_REM to "outline", Repo.K_CUR to "bar"))
        }
        findViewById<Button>(R.id.pre_dense).setOnClickListener {
            preset(mapOf(Repo.K_THEME to "paper", Repo.K_RADIUS to 0, Repo.K_SHADOW to "none",
                Repo.K_FONT to "mix", Repo.K_HEAD to "date", Repo.K_DENS to "tight",
                Repo.K_DIV to "line", Repo.K_NUM to "bare", Repo.K_NOWMODE to "off",
                Repo.K_TCH to "right", Repo.K_PAST to "hide", Repo.K_REM to "stripe", Repo.K_CUR to "bold"))
        }
        findViewById<Button>(R.id.pre_inv).setOnClickListener {
            preset(mapOf(Repo.K_THEME to "coal", Repo.K_RADIUS to 8, Repo.K_SHADOW to "soft",
                Repo.K_FONT to "grotesk", Repo.K_HEAD to "both", Repo.K_DENS to "norm",
                Repo.K_DIV to "none", Repo.K_NUM to "square", Repo.K_NOWMODE to "bar",
                Repo.K_TCH to "right", Repo.K_PAST to "dim", Repo.K_REM to "invert", Repo.K_CUR to "invert"))
        }

        findViewById<Button>(R.id.cfg_save).setOnClickListener {
            p.edit()
                .putString(Repo.K_URL, url.text.toString().trim().ifBlank { Repo.DEF_URL })
                .putString(Repo.K_CLASS, cls.text.toString().trim().ifBlank { "10 и" })
                .putString(Repo.K_OVR, ovr.text.toString().trim().ifBlank { Repo.DEF_OVR })
                .apply()
            ScheduleWidget.schedule(this)
            refresh(status)
            toast("Сохранено · обновляю")
        }
        findViewById<Button>(R.id.cfg_refresh).setOnClickListener { refresh(status) }
        findViewById<Button>(R.id.cfg_done).setOnClickListener { finish() }

        // первый запуск: подтянуть данные и отрисовать
        ScheduleWidget.kick(this)
        Render.renderAll(this)
    }

    private fun selfTest(report: TextView) {
        val sb = StringBuilder()
        val host = LinearLayout(this)
        var fails = 0

        fun tryLayout(name: String, layoutId: Int) {
            try {
                val rv = RemoteViews(packageName, layoutId)
                rv.apply(this, host)
                sb.append("OK   ").append(name).append("\n")
            } catch (t: Throwable) {
                fails++
                sb.append("FAIL ").append(name).append("\n")
                sb.append("     ").append(t.javaClass.name).append("\n")
                sb.append("     ").append(t.message ?: "без текста").append("\n")
                var c = t.cause
                var depth = 0
                while (c != null && depth < 3) {
                    sb.append("  <- ").append(c.javaClass.simpleName)
                        .append(": ").append(c.message ?: "").append("\n")
                    c = c.cause
                    depth++
                }
            }
        }

        tryLayout("widget_boot", R.layout.widget_boot)
        tryLayout("widget", R.layout.widget)
        tryLayout("row", R.layout.row)
        tryLayout("row_air", R.layout.row_air)
        tryLayout("row_tight", R.layout.row_tight)

        try {
            Render.renderAll(this)
            sb.append("OK   Render.renderAll\n")
        } catch (t: Throwable) {
            fails++
            sb.append("FAIL Render.renderAll\n     ")
                .append(t.javaClass.name).append(": ").append(t.message ?: "").append("\n")
        }

        try {
            val ids = ScheduleWidget.ids(this)
            sb.append("виджетов на столе: ").append(ids.size).append("\n")
            if (ids.isEmpty()) sb.append("ВАЖНО: виджет не добавлен или лаунчер его не зарегистрировал\n")
        } catch (t: Throwable) {
            sb.append("FAIL ids: ").append(t.message ?: "").append("\n")
        }

        sb.append(if (fails == 0) "итог: всё разворачивается" else "итог: проблем — $fails")
        report.text = sb.toString()
        toast(if (fails == 0) "Проверка пройдена" else "Найдены проблемы: $fails")
    }

    private fun refresh(status: TextView) {
        status.text = "загрузка…"
        Thread {
            val ok = Repo.fetch(this)
            runOnUiThread {
                Render.renderAll(this)
                status.text = if (ok) Repo.stampText(this) else "не удалось скачать файл"
                toast(if (ok) "Расписание обновлено" else "Файл недоступен")
            }
        }.start()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
