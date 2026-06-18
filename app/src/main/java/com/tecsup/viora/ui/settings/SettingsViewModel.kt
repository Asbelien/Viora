package com.tecsup.viora.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.viora.domain.repository.AuthRepository
import com.tecsup.viora.domain.repository.ShoppingRepository
import com.tecsup.viora.notifications.MealReminderWorker
import com.tecsup.viora.notifications.MotivationWorker
import com.tecsup.viora.notifications.NotificationHelper
import com.tecsup.viora.notifications.PushNotificationManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authRepository: AuthRepository,
    private val shoppingRepository: ShoppingRepository
) : ViewModel() {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _pushNotificationsEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_PUSH, true)
    )
    val pushNotificationsEnabled: StateFlow<Boolean> = _pushNotificationsEnabled.asStateFlow()

    private val _systemNotificationsEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_SYSTEM, true)
    )
    val systemNotificationsEnabled: StateFlow<Boolean> = _systemNotificationsEnabled.asStateFlow()

    private val _mealRemindersEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_MEAL_REMINDERS, true)
    )
    val mealRemindersEnabled: StateFlow<Boolean> = _mealRemindersEnabled.asStateFlow()

    private val _motivationEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_MOTIVATION, true)
    )
    val motivationEnabled: StateFlow<Boolean> = _motivationEnabled.asStateFlow()

    private val _notificationsPermissionGranted = MutableStateFlow(
        NotificationHelper.areNotificationsEnabled(context)
    )
    val notificationsPermissionGranted: StateFlow<Boolean> =
        _notificationsPermissionGranted.asStateFlow()

    private val _cachedRecipesCount = MutableStateFlow(0)
    val cachedRecipesCount: StateFlow<Int> = _cachedRecipesCount.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isLoggingOut = MutableStateFlow(false)
    val isLoggingOut: StateFlow<Boolean> = _isLoggingOut.asStateFlow()

    init {
        refreshNotificationPermission()
        refreshCacheCount()
        applyPushSubscription(_pushNotificationsEnabled.value)
        syncLocalWorkers()
    }

    fun refreshNotificationPermission() {
        _notificationsPermissionGranted.value = NotificationHelper.areNotificationsEnabled(context)
    }

    fun refreshCacheCount() {
        viewModelScope.launch {
            _cachedRecipesCount.value = shoppingRepository.getCachedRecipeCount()
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun openSystemNotificationSettings() {
        val intent = Intent().apply {
            action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            data = Uri.parse("package:${context.packageName}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    fun setPushNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PUSH, enabled).apply()
        _pushNotificationsEnabled.value = enabled
        applyPushSubscription(enabled)
        _actionMessage.value = if (enabled) {
            "Alertas activadas"
        } else {
            "Alertas desactivadas"
        }
    }

    fun setSystemNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SYSTEM, enabled).apply()
        _systemNotificationsEnabled.value = enabled
        syncLocalWorkers()
        _actionMessage.value = if (enabled) {
            "Recordatorios activados"
        } else {
            "Recordatorios desactivados"
        }
    }

    fun setMealRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MEAL_REMINDERS, enabled).apply()
        _mealRemindersEnabled.value = enabled
        syncLocalWorkers()
    }

    fun setMotivationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MOTIVATION, enabled).apply()
        _motivationEnabled.value = enabled
        syncLocalWorkers()
    }

    fun sendTestSystemNotification() {
        if (!NotificationHelper.areNotificationsEnabled(context)) {
            _actionMessage.value = "Activa el permiso de notificaciones en el sistema"
            return
        }
        NotificationHelper.showTestNotification(context)
        _actionMessage.value = "Notificación de prueba enviada"
    }

    fun sendTestPushNotification() {
        if (!NotificationHelper.areNotificationsEnabled(context)) {
            _actionMessage.value = "Activa el permiso de notificaciones en el sistema"
            return
        }
        NotificationHelper.showPushNotification(
            context = context,
            title = "Viora Push — simulación",
            body = "Así se verá una alerta push de Firebase Cloud Messaging."
        )
        _actionMessage.value = "Notificación push de prueba enviada"
    }

    fun clearLocalCache() {
        viewModelScope.launch {
            shoppingRepository.clearLocalCache()
            refreshCacheCount()
            _actionMessage.value = "Caché actualizada"
        }
    }

    fun logout() {
        viewModelScope.launch {
            _isLoggingOut.value = true
            authRepository.logout()
            _isLoggingOut.value = false
        }
    }

    private fun applyPushSubscription(enabled: Boolean) {
        PushNotificationManager.setPushEnabled(context, enabled)
    }

    private fun syncLocalWorkers() {
        val systemOn = _systemNotificationsEnabled.value
        if (systemOn && _mealRemindersEnabled.value) {
            MealReminderWorker.schedule(context)
        } else {
            MealReminderWorker.cancel(context)
        }
        if (systemOn && _motivationEnabled.value) {
            MotivationWorker.schedule(context)
        } else {
            MotivationWorker.cancel(context)
        }
    }

    companion object {
        const val PREFS_NAME = "viora_settings"
        const val KEY_PUSH = "push_notifications_enabled"
        const val KEY_SYSTEM = "system_notifications_enabled"
        const val KEY_MEAL_REMINDERS = "meal_reminders_enabled"
        const val KEY_MOTIVATION = "motivation_enabled"
    }
}
