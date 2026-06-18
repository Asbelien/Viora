package com.tecsup.viora.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.tecsup.viora.MainActivity
import com.tecsup.viora.R

object NotificationHelper {

    const val CHANNEL_PUSH_ID = "viora_push"
    const val CHANNEL_LOCAL_ID = "viora_local"
    const val CHANNEL_PUSH_NAME = "Alertas push"
    const val CHANNEL_LOCAL_NAME = "Recordatorios del sistema"

    const val MEAL_REMINDER_ID = 1001
    const val MOTIVATION_ID = 1002
    const val TEST_NOTIFICATION_ID = 1003
    const val PUSH_NOTIFICATION_ID = 1004

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_PUSH_ID,
                CHANNEL_PUSH_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones push de Firebase Cloud Messaging"
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_LOCAL_ID,
                CHANNEL_LOCAL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Recordatorios locales programados en el dispositivo"
            }
        )
    }

    fun areNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun showPushNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int = PUSH_NOTIFICATION_ID
    ) {
        show(
            context = context,
            channelId = CHANNEL_PUSH_ID,
            title = title,
            body = body,
            notificationId = notificationId
        )
    }

    fun showLocalNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int = System.currentTimeMillis().toInt()
    ) {
        show(
            context = context,
            channelId = CHANNEL_LOCAL_ID,
            title = title,
            body = body,
            notificationId = notificationId
        )
    }

    fun showMealReminder(context: Context) {
        showLocalNotification(
            context = context,
            title = "Hora de comer",
            body = "Revisa tu plan y escanea lo que comiste hoy en Viora.",
            notificationId = MEAL_REMINDER_ID
        )
    }

    fun showTestNotification(context: Context) {
        showLocalNotification(
            context = context,
            title = "Viora — prueba de notificación",
            body = "Las notificaciones del sistema están activas y funcionando correctamente.",
            notificationId = TEST_NOTIFICATION_ID
        )
    }

    private fun show(
        context: Context,
        channelId: String,
        title: String,
        body: String,
        notificationId: Int
    ) {
        if (!areNotificationsEnabled(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (channelId == CHANNEL_PUSH_ID) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}
