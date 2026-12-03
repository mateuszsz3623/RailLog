package pl.raillog.app.core.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("raillog_app_prefs", Context.MODE_PRIVATE)
    private val _distanceEnabled = MutableStateFlow(preferences.getBoolean(KEY_DISTANCE_ENABLED, false))
    val distanceEnabledFlow: StateFlow<Boolean> = _distanceEnabled.asStateFlow()
    private val _hiddenYearReview = MutableStateFlow(readHiddenYearReview())
    val hiddenYearReviewFlow: StateFlow<Int?> = _hiddenYearReview.asStateFlow()

    var distanceEnabled: Boolean
        get() = preferences.getBoolean(KEY_DISTANCE_ENABLED, false)
        set(value) {
            preferences.edit().putBoolean(KEY_DISTANCE_ENABLED, value).apply()
            _distanceEnabled.value = value
        }

    var hiddenYearReview: Int?
        get() = readHiddenYearReview()
        set(value) {
            preferences.edit()
                .putInt(KEY_HIDDEN_YEAR_REVIEW, value ?: NO_HIDDEN_YEAR_REVIEW)
                .apply()
            _hiddenYearReview.value = value
        }

    private fun readHiddenYearReview(): Int? =
        preferences.getInt(KEY_HIDDEN_YEAR_REVIEW, NO_HIDDEN_YEAR_REVIEW)
            .takeUnless { it == NO_HIDDEN_YEAR_REVIEW }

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
        private const val KEY_HIDDEN_YEAR_REVIEW = "hidden_year_review"
        private const val NO_HIDDEN_YEAR_REVIEW = Int.MIN_VALUE
    }
}

internal fun shouldShowOnboarding(onboardingDone: Boolean, hasDuties: Boolean): Boolean =
    !onboardingDone && !hasDuties
