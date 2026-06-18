package com.tecsup.viora

import android.app.Application
import com.tecsup.viora.notifications.MealReminderWorker
import com.tecsup.viora.notifications.MotivationWorker
import com.tecsup.viora.notifications.NotificationHelper
import com.tecsup.viora.ui.settings.SettingsViewModel
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class VioraApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)
        scheduleWorkersFromPreferences()
    }

    private fun scheduleWorkersFromPreferences() {
        val prefs = getSharedPreferences(SettingsViewModel.PREFS_NAME, MODE_PRIVATE)
        val systemOn = prefs.getBoolean(SettingsViewModel.KEY_SYSTEM, true)
        if (!systemOn) return
        if (prefs.getBoolean(SettingsViewModel.KEY_MEAL_REMINDERS, true)) {
            MealReminderWorker.schedule(this)
        }
        if (prefs.getBoolean(SettingsViewModel.KEY_MOTIVATION, true)) {
            MotivationWorker.schedule(this)
        }
    }
}
