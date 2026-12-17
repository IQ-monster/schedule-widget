package ru.school.schedule10i

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val REQ = 41

        private fun pi(c: Context): PendingIntent {
            val i = Intent(c, AlarmReceiver::class.java).setAction("ru.school.schedule10i.FLIP")
            return PendingIntent.getBroadcast(
                c, REQ, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun arm(c: Context) {
            val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val hour = Repo.switchHour(c)
            var target: ZonedDateTime = Repo.now().withHour(hour).withMinute(0).withSecond(30).withNano(0)
            if (!target.isAfter(Repo.now())) target = target.plusDays(1)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.toInstant().toEpochMilli(), pi(c))
        }

        fun cancel(c: Context) {
            val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(pi(c))
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        Thread {
            try {
                Repo.fetch(context)
                Render.renderAll(context)
                arm(context)
            } finally {
                pending.finish()
            }
        }.start()
    }
}
