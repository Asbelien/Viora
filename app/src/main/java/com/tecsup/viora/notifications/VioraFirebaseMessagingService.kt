package com.tecsup.viora.notifications

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.tecsup.viora.ui.settings.SettingsViewModel

class VioraFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM token: $token")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val prefs = getSharedPreferences(SettingsViewModel.PREFS_NAME, MODE_PRIVATE)
        if (!prefs.getBoolean(SettingsViewModel.KEY_PUSH, true)) return

        val title = message.notification?.title ?: message.data["title"] ?: "Viora"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "Tienes una nueva notificación de tu plan nutricional"
        NotificationHelper.showPushNotification(this, title, body)
    }

    companion object {
        private const val TAG = "VioraFCM"
    }
}
