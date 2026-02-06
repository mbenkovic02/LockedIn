package com.example.lockedin.notifications

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class WorkoutReminderWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {

    override fun doWork(): Result {
        NotificationHelper.sendReminder(applicationContext)
        return Result.success()
    }
}
