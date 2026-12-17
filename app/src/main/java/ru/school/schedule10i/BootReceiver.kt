package ru.school.schedule10i

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ScheduleWidget.schedule(context)
        ScheduleWidget.kick(context)
    }
}
