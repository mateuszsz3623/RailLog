package pl.raillog.app.core.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("raillog_app_prefs", Context.MODE_PRIVATE)
    private val _distanceEnabled = MutableStateFlow(preferences.getBoolean(KEY_DISTANCE_ENABLED, false))
    val distanceEnabledFlow: StateFlow<Boolean> = _distanceEnabled.asStateFlow()

    var distanceEnabled: Boolean
        get() = preferences.getBoolean(KEY_DISTANCE_ENABLED, false)
        set(value) {
            preferences.edit().putBoolean(KEY_DISTANCE_ENABLED, value).apply()
            _distanceEnabled.value = value
        }

    var onboardingDone: Boolean
        get() = preferences.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) { preferences.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply() }

    var afterDutyReminderEnabled: Boolean
        get() = preferences.getBoolean(KEY_AFTER_DUTY_REMINDER, false)
        set(value) { preferences.edit().putBoolean(KEY_AFTER_DUTY_REMINDER, value).apply() }

    var dailyReminderEnabled: Boolean
        get() = preferences.getBoolean(KEY_DAILY_REMINDER, false)
        set(value) { preferences.edit().putBoolean(KEY_DAILY_REMINDER, value).apply() }

    var dailyReminderTime: String
        get() = preferences.getString(KEY_DAILY_TIME, "21:00") ?: "21:00"
        set(value) { preferences.edit().putString(KEY_DAILY_TIME, value).apply() }

    fun wasReminderDelivered(key: String): Boolean = preferences.getStringSet(KEY_DELIVERED_REMINDERS, emptySet())?.contains(key) == true

    fun markReminderDelivered(key: String) {
        val delivered = preferences.getStringSet(KEY_DELIVERED_REMINDERS, emptySet()).orEmpty().toMutableSet()
        delivered += key
        preferences.edit().putStringSet(KEY_DELIVERED_REMINDERS, delivered.toList().takeLast(MAX_REMINDER_KEYS).toSet()).apply()
    }

    companion object {
        private const val KEY_DELIVERED_REMINDERS = "delivered_reminder_notifications"
        private const val MAX_REMINDER_KEYS = 50
        private const val KEY_AFTER_DUTY_REMINDER = "after_duty_reminder"
        private const val KEY_DAILY_REMINDER = "daily_reminder"
        private const val KEY_DAILY_TIME = "daily_reminder_time"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_DISTANCE_ENABLED = "distance_enabled"
    }
}

internal fun shouldShowOnboarding(onboardingDone: Boolean, hasDuties: Boolean): Boolean =
    !onboardingDone && !hasDuties
