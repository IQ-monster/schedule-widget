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
        setResult(RESULT_CANCELED)

        widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val p = Repo.prefs(this)

        val url = findViewById<EditText>(R.id.cfg_url)
        val cls = findViewById<EditText>(R.id.cfg_class)
        val ovr = findViewById<EditText>(R.id.cfg_ovr)
        val hour = findViewById<SeekBar>(R.id.cfg_hour)
        val hourVal = findViewById<TextView>(R.id.cfg_hour_val)
        val gap = findViewById<SeekBar>(R.id.cfg_gap)
        val gapVal = findViewById<TextView>(R.id.cfg_gap_val)
        val theme = findViewById<Switch>(R.id.cfg_theme)
        val teachers = findViewById<Switch>(R.id.cfg_teachers)
        val rooms = findViewById<Switch>(R.id.cfg_rooms)
        val past = findViewById<Spinner>(R.id.cfg_past)
        val sep = findViewById<Spinner>(R.id.cfg_sep)
        val nowMode = findViewById<Spinner>(R.id.cfg_nowmode)
        val status = findViewById<TextView>(R.id.cfg_status)

        url.setText(Repo.url(this))
        cls.setText(Repo.myClass(this))
        ovr.setText(Repo.ovr(this))
        hour.max = 10
        hour.progress = Repo.switchHour(this) - 12
        hourVal.text = "${Repo.switchHour(this)}:00"
        val gaps = listOf(15, 30, 60, 120)
        gap.max = gaps.size - 1
        gap.progress = gaps.indexOf(Repo.minutes(this)).coerceAtLeast(0)
        gapVal.text = "${Repo.minutes(this)} мин"
        theme.isChecked = Repo.dark(this)
        teachers.isChecked = Repo.teachers(this)
        rooms.isChecked = Repo.rooms(this)

        val nowOpts = listOf("Одна строка (компактно)", "Полный блок", "Скрыть совсем")
        val nowKeys = listOf("compact", "full", "off")
        nowMode.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, nowOpts)
        nowMode.setSelection(nowKeys.indexOf(Repo.nowMode(this)).coerceAtLeast(0))

        val pastOpts = listOf("Приглушать", "Скрывать", "Показывать все")
        val pastKeys = listOf("dim", "hide", "show")
        past.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, pastOpts)
        past.setSelection(pastKeys.indexOf(Repo.past(this)).coerceAtLeast(0))

        val sepOpts = listOf("206 / 204", "206/204", "206 · 204", "206 | 204")
        val sepKeys = listOf(" / ", "/", " · ", " | ")
        sep.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, sepOpts)
        sep.setSelection(sepKeys.indexOf(Repo.sep(this)).coerceAtLeast(0))

        fun stamp() { status.text = Repo.stampText(this) }
        stamp()

        nowMode.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(a: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                p.edit().putString(Repo.K_NOWMODE, nowKeys[pos]).apply()
                Render.renderAll(this@ConfigActivity)
            }
            override fun onNothingSelected(a: AdapterView<*>?) {}
        }

        hour.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, v: Int, u: Boolean) {
                hourVal.text = "${v + 12}:00"
                p.edit().putInt(Repo.K_SWITCH, v + 12).apply()
                AlarmReceiver.arm(this@ConfigActivity)
                Render.renderAll(this@ConfigActivity)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        gap.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, v: Int, u: Boolean) {
                val m = gaps[v.coerceIn(0, gaps.size - 1)]
                gapVal.text = "$m мин"
                p.edit().putInt(Repo.K_MINUTES, m).apply()
                ScheduleWidget.schedule(this@ConfigActivity)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        theme.setOnCheckedChangeListener { _, v -> p.edit().putBoolean(Repo.K_THEME, v).apply(); Render.renderAll(this) }
        teachers.setOnCheckedChangeListener { _, v -> p.edit().putBoolean(Repo.K_TEACHERS, v).apply(); Render.renderAll(this) }
        rooms.setOnCheckedChangeListener { _, v -> p.edit().putBoolean(Repo.K_ROOMS, v).apply(); Render.renderAll(this) }

        past.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(a: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                p.edit().putString(Repo.K_PAST, pastKeys[pos]).apply(); Render.renderAll(this@ConfigActivity)
            }
            override fun onNothingSelected(a: AdapterView<*>?) {}
        }
        sep.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(a: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                p.edit().putString(Repo.K_SEP, sepKeys[pos]).apply(); Render.renderAll(this@ConfigActivity)
            }
            override fun onNothingSelected(a: AdapterView<*>?) {}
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
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                Render.render(this, AppWidgetManager.getInstance(this), widgetId)
                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                finish()
            }
        }

        findViewById<Button>(R.id.cfg_refresh).setOnClickListener { refresh(status) }

        findViewById<Button>(R.id.cfg_reset).setOnClickListener {
            p.edit().clear().apply()
            url.setText(Repo.DEF_URL); cls.setText("10 и"); ovr.setText(Repo.DEF_OVR)
            hour.progress = 5; hourVal.text = "17:00"
            gap.progress = 1; gapVal.text = "30 мин"
            theme.isChecked = false; teachers.isChecked = true; rooms.isChecked = true
            nowMode.setSelection(0); past.setSelection(0); sep.setSelection(0)
            ScheduleWidget.schedule(this)
            Render.renderAll(this)
            toast("Настройки сброшены")
        }

        findViewById<Button>(R.id.cfg_done).setOnClickListener {
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
            }
            finish()
        }
    }

    private fun refresh(status: TextView) {
        status.text = "загрузка…"
        Thread {
            val ok = Repo.fetch(this)
            runOnUiThread {
                Render.renderAll(this)
                status.text = if (ok) Repo.stampText(this) else "не удалось скачать файл"
                toast(if (ok) "Расписание обновлено ✓" else "Файл недоступен")
            }
        }.start()
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
