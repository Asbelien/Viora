package com.tecsup.viora.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class MealReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_SYSTEM, true)) return Result.success()
        if (!prefs.getBoolean(KEY_MEAL_REMINDERS, true)) return Result.success()

        NotificationHelper.showMealReminder(applicationContext)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "viora_meal_reminder"
        private const val PREFS = "viora_settings"
        private const val KEY_SYSTEM = "system_notifications_enabled"
        private const val KEY_MEAL_REMINDERS = "meal_reminders_enabled"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<MealReminderWorker>(24, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
