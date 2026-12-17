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
import android.widget.RemoteViews
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class ConfigActivity : Activity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_config)

        widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))

        val p = Repo.prefs(this)

        fun spinner(id: Int, key: String, keys: List<String>, labels: List<String>, current: String) {
            val s = findViewById<Spinner>(id)
            s.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
            s.setSelection(keys.indexOf(current).coerceAtLeast(0))
            s.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(a: AdapterView<*>?, v: View?, pos: Int, id2: Long) {
                    p.edit().putString(key, keys[pos]).apply()
                    Render.renderAll(this@ConfigActivity)
                }
                override fun onNothingSelected(a: AdapterView<*>?) {}
            }
        }

        spinner(R.id.cfg_tint, Repo.K_TINT, listOf("dark", "light", "violet", "magenta"),
            listOf("Слива — утверждённый", "Светлое стекло", "Виолетовое стекло", "Маджента"), Repo.tint(this))
        spinner(R.id.cfg_now, Repo.K_NOW, listOf("off", "bar"),
            listOf("Выключена — утверждено", "Одна строка"), Repo.nowMode(this))
        spinner(R.id.cfg_tch, Repo.K_TCH, listOf("right", "under", "off"),
            listOf("Справа от урока", "Под уроком", "Скрыть"), Repo.tch(this))
        spinner(R.id.cfg_num, Repo.K_NUM, listOf("soft", "circle", "grad", "bare"),
            listOf("Мягкий квадрат", "Круг", "Градиент", "Просто цифра"), Repo.numStyle(this))
        spinner(R.id.cfg_div, Repo.K_DIV, listOf("none", "line"),
            listOf("Без разделителей", "Тонкие линии"), Repo.div(this))
        spinner(R.id.cfg_cur, Repo.K_CUR, listOf("glow", "bar", "color"),
            listOf("Свечение строки", "Полоса слева", "Цвет названия"), Repo.cur(this))

        val fsBar = findViewById<SeekBar>(R.id.cfg_fs)
        val fsVal = findViewById<TextView>(R.id.cfg_fs_val)
        fsBar.max = 7
        fsBar.progress = (Repo.fs(this) - 12).coerceIn(0, 7)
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

        val hourBar = findViewById<SeekBar>(R.id.cfg_hour)
        val hourVal = findViewById<TextView>(R.id.cfg_hour_val)
        hourBar.max = 10
        hourBar.progress = (Repo.switchHour(this) - 12).coerceIn(0, 10)
        hourVal.text = Repo.switchHour(this).toString() + ":00"
        hourBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, v: Int, u: Boolean) {
                hourVal.text = (v + 12).toString() + ":00"
                p.edit().putInt(Repo.K_SWITCH, v + 12).apply()
                AlarmReceiver.arm(this@ConfigActivity)
                Render.renderAll(this@ConfigActivity)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        val roomsSw = findViewById<Switch>(R.id.cfg_rooms)
        roomsSw.isChecked = Repo.rooms(this)
        roomsSw.setOnCheckedChangeListener { _, v ->
            p.edit().putBoolean(Repo.K_ROOMS, v).apply()
            Render.renderAll(this)
        }
        val pastSw = findViewById<Switch>(R.id.cfg_past)
        pastSw.isChecked = Repo.dimPast(this)
        pastSw.setOnCheckedChangeListener { _, v ->
            p.edit().putBoolean(Repo.K_PAST, v).apply()
            Render.renderAll(this)
        }

        val url = findViewById<EditText>(R.id.cfg_url)
        url.setText(Repo.url(this))
        val cls = findViewById<EditText>(R.id.cfg_class)
        cls.setText(Repo.myClass(this))
        val ovr = findViewById<EditText>(R.id.cfg_ovr)
        ovr.setText(Repo.ovr(this))

        val status = findViewById<TextView>(R.id.cfg_status)
        status.text = Repo.stampText(this)
        val report = findViewById<TextView>(R.id.cfg_report)

        findViewById<Button>(R.id.cfg_test).setOnClickListener { selfTest(report) }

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
        findViewById<Button>(R.id.cfg_reset).setOnClickListener {
            p.edit()
                .putString(Repo.K_TINT, "dark")
                .putInt(Repo.K_FS, 15)
                .putString(Repo.K_NOW, "off")
                .putString(Repo.K_TCH, "right")
                .putString(Repo.K_NUM, "soft")
                .putString(Repo.K_DIV, "none")
                .putString(Repo.K_CUR, "glow")
                .putBoolean(Repo.K_ROOMS, true)
                .putBoolean(Repo.K_PAST, true)
                .apply()
            Render.renderAll(this)
            toast("Утверждённый вид восстановлен")
            recreate()
        }
        findViewById<Button>(R.id.cfg_done).setOnClickListener { finish() }

        ScheduleWidget.kick(this)
        Render.renderAll(this)
    }

    private fun selfTest(report: TextView) {
        val sb = StringBuilder()
        val host = LinearLayout(this)
        var fails = 0

        fun tryLayout(name: String, layoutId: Int) {
            try {
                RemoteViews(packageName, layoutId).apply(this, host)
                sb.append("OK   ").append(name).append("\n")
            } catch (t: Throwable) {
                fails++
                sb.append("FAIL ").append(name).append("\n")
                sb.append("     ").append(t.javaClass.name).append("\n")
                sb.append("     ").append(t.message ?: "без текста").append("\n")
                var c = t.cause
                var depth = 0
                while (c != null && depth < 3) {
                    sb.append("  <- ").append(c.javaClass.simpleName).append(": ")
                        .append(c.message ?: "").append("\n")
                    c = c.cause
                    depth++
                }
            }
        }

        tryLayout("widget_boot", R.layout.widget_boot)
        tryLayout("widget", R.layout.widget)
        tryLayout("row", R.layout.row)

        try {
            Render.renderAll(this)
            sb.append("OK   Render.renderAll\n")
        } catch (t: Throwable) {
            fails++
            sb.append("FAIL Render: ").append(t.javaClass.name)
                .append(": ").append(t.message ?: "").append("\n")
        }

        try {
            val ids = ScheduleWidget.ids(this)
            sb.append("виджетов на столе: ").append(ids.size).append("\n")
            if (ids.isEmpty()) sb.append("ВАЖНО: виджет не добавлен на рабочий стол\n")
        } catch (t: Throwable) {
            sb.append("FAIL ids: ").append(t.message ?: "").append("\n")
        }

        sb.append(if (fails == 0) "итог: всё разворачивается" else "итог: проблем — " + fails)
        report.text = sb.toString()
        toast(if (fails == 0) "Проверка пройдена" else "Найдены проблемы: " + fails)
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

    private fun toast(s: String) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    }
}
