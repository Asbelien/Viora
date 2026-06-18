package com.tecsup.viora.notifications

import android.content.Context
import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging

object PushNotificationManager {

    private const val TAG = "VioraPush"
    const val TOPIC_GENERAL = "viora_general"

    fun setPushEnabled(context: Context, enabled: Boolean) {
        val messaging = FirebaseMessaging.getInstance()
        if (enabled) {
            messaging.subscribeToTopic(TOPIC_GENERAL)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Log.d(TAG, "Suscrito al topic $TOPIC_GENERAL")
                    }
                }
        } else {
            messaging.unsubscribeFromTopic(TOPIC_GENERAL)
        }
    }

    fun fetchToken(onToken: (String) -> Unit) {
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { onToken(it) }
            .addOnFailureListener { onToken("") }
    }
}
