package ru.school.schedule10i

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class RefreshWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        Repo.fetch(applicationContext)
        Render.renderAll(applicationContext)
        AlarmReceiver.arm(applicationContext)
        return Result.success()
    }
}
