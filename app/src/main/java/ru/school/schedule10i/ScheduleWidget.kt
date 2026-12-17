package ru.school.schedule10i

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class ScheduleWidget : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH = "ru.school.schedule10i.REFRESH"

        fun ids(c: Context): IntArray {
            return AppWidgetManager.getInstance(c)
                .getAppWidgetIds(ComponentName(c, ScheduleWidget::class.java))
        }

        fun kick(c: Context) {
            WorkManager.getInstance(c).enqueue(OneTimeWorkRequestBuilder<RefreshWorker>().build())
        }

        fun schedule(c: Context) {
            val mins = Repo.minutes(c).coerceAtLeast(15).toLong()
            val req = PeriodicWorkRequestBuilder<RefreshWorker>(mins, TimeUnit.MINUTES)
                .setInitialDelay(1, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(c).enqueueUniquePeriodicWork(
                "schedule-refresh", ExistingPeriodicWorkPolicy.UPDATE, req
            )
            AlarmReceiver.arm(c)
        }
    }

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        for (id in ids) Render.render(context, mgr, id)
        kick(context)
        schedule(context)
    }

    override fun onAppWidgetOptionsChanged(c: Context, mgr: AppWidgetManager, id: Int, newOptions: Bundle) {
        Render.render(c, mgr, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            Render.renderAll(context)
            kick(context)
        }
    }

    override fun onEnabled(context: Context) {
        schedule(context)
    }

    override fun onDisabled(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork("schedule-refresh")
        AlarmReceiver.cancel(context)
    }
}
