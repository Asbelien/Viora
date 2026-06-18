package com.tecsup.viora.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.Calendar
import java.util.concurrent.TimeUnit

class MotivationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_SYSTEM, true)) return Result.success()
        if (!prefs.getBoolean(KEY_MOTIVATION_ENABLED, true)) return Result.success()

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val (title, body) = when (hour) {
            in 8..10 -> "🌅 Buenos días" to "Tu plan de comidas te espera en Viora. ¡Empieza fuerte hoy!"
            in 13..14 -> "🥗 Hora del almuerzo" to "Revisa tu plan y marca tu comida completada."
            in 19..20 -> "🌙 Cierra el día bien" to "¿Completaste tus comidas? Registra tu progreso en Viora."
            else -> return Result.success()
        }

        NotificationHelper.showLocalNotification(
            context = applicationContext,
            title = title,
            body = body,
            notificationId = NOTIFICATION_ID
        )
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "viora_motivation"
        private const val NOTIFICATION_ID = 1002
        private const val PREFS = "viora_settings"
        private const val KEY_SYSTEM = "system_notifications_enabled"
        private const val KEY_MOTIVATION_ENABLED = "motivation_enabled"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<MotivationWorker>(6, TimeUnit.HOURS).build()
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
