package pl.raillog.app.core.util

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("raillog_app_prefs", Context.MODE_PRIVATE)
    private val _distanceEnabled = MutableStateFlow(preferences.getBoolean(KEY_DISTANCE_ENABLED, false))
    val distanceEnabledFlow: StateFlow<Boolean> = _distanceEnabled.asStateFlow()
    private val _hiddenYearReview = MutableStateFlow(readHiddenYearReview())
    val hiddenYearReviewFlow: StateFlow<Int?> = _hiddenYearReview.asStateFlow()
    private val _driveLastBackupAt = MutableStateFlow(preferences.getLong("drive_last_backup_at", 0L))
    val driveLastBackupAtFlow: StateFlow<Long> = _driveLastBackupAt.asStateFlow()
    var calendarId: Long
        get() = synchronized(CALENDAR_CONFIG_LOCK) { preferences.getLong("calendar_id", -1L) }
        set(value) { synchronized(CALENDAR_CONFIG_LOCK) { preferences.edit().putLong("calendar_id", value).apply() } }
    var calendarPlanEnabled: Boolean
        get() = synchronized(CALENDAR_CONFIG_LOCK) { preferences.getBoolean("calendar_plan_enabled", false) }
        set(value) { synchronized(CALENDAR_CONFIG_LOCK) { preferences.edit().putBoolean("calendar_plan_enabled", value).apply() } }
    var calendarDutiesEnabled: Boolean
        get() = synchronized(CALENDAR_CONFIG_LOCK) { preferences.getBoolean("calendar_duties_enabled", false) }
        set(value) { synchronized(CALENDAR_CONFIG_LOCK) { preferences.edit().putBoolean("calendar_duties_enabled", value).apply() } }

    data class CalendarSyncSettings(val calendarId: Long, val planEnabled: Boolean, val dutiesEnabled: Boolean)
    fun calendarSyncSettings(): CalendarSyncSettings = synchronized(CALENDAR_CONFIG_LOCK) {
        CalendarSyncSettings(preferences.getLong("calendar_id", -1L),
            preferences.getBoolean("calendar_plan_enabled", false),
            preferences.getBoolean("calendar_duties_enabled", false))
    }
    fun disableCalendarSyncIfSelected(calendarId: Long): Boolean = synchronized(CALENDAR_CONFIG_LOCK) {
        if (preferences.getLong("calendar_id", -1L) != calendarId) return@synchronized false
        preferences.edit().putBoolean("calendar_plan_enabled", false).putBoolean("calendar_duties_enabled", false).apply()
        true
    }

    private val driveLastBackupListener = SharedPreferences.OnSharedPreferenceChangeListener { shared, key ->
            if (key == "drive_last_backup_at") _driveLastBackupAt.value = shared.getLong(key, 0L)
    }

    init { preferences.registerOnSharedPreferenceChangeListener(driveLastBackupListener) }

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

    var driveBackupEnabled: Boolean
        get() = preferences.getBoolean("drive_backup_enabled", false)
        set(value) { preferences.edit().putBoolean("drive_backup_enabled", value).apply() }
    var driveConnected: Boolean
        get() = preferences.getBoolean("drive_connected", false)
        set(value) { preferences.edit().putBoolean("drive_connected", value).apply() }
    var driveBackupIntervalDays: Int
        get() = preferences.getInt("drive_backup_interval_days", 0)
        set(value) { preferences.edit().putInt("drive_backup_interval_days", value.coerceIn(0, 7)).apply() }
    var driveBackupWifiOnly: Boolean
        get() = preferences.getBoolean("drive_backup_wifi_only", false)
        set(value) { preferences.edit().putBoolean("drive_backup_wifi_only", value).apply() }
    var driveLastBackupAt: Long
        get() = preferences.getLong("drive_last_backup_at", 0L)
        set(value) { preferences.edit().putLong("drive_last_backup_at", value).apply() }
    var driveLastDataUpdatedAt: Long
        get() = preferences.getLong("drive_last_data_updated_at", 0L)
        set(value) { preferences.edit().putLong("drive_last_data_updated_at", value).apply() }
    var driveLastDutyCount: Int
        get() = preferences.getInt("drive_last_duty_count", -1)
        set(value) { preferences.edit().putInt("drive_last_duty_count", value).apply() }
    var driveRetentionPending: Boolean
        get() = preferences.getBoolean("drive_retention_pending", false)
        set(value) { preferences.edit().putBoolean("drive_retention_pending", value).apply() }
    val driveSessionGeneration: Long
        get() = preferences.getLong("drive_session_generation", 0L)

    fun beginDriveSession(): Long {
        val next = driveSessionGeneration + 1
        preferences.edit().putBoolean("drive_connected", true).putLong("drive_session_generation", next)
            .putLong("drive_last_backup_at", 0L).putLong("drive_last_data_updated_at", 0L)
            .putInt("drive_last_duty_count", -1).putBoolean("drive_retention_pending", false).apply()
        _driveLastBackupAt.value = 0L
        return next
    }

    fun recordDriveBackup(timestamp: Long, updatedAt: Long, dutyCount: Int) {
        preferences.edit().putLong("drive_last_backup_at", timestamp)
            .putLong("drive_last_data_updated_at", updatedAt)
            .putInt("drive_last_duty_count", dutyCount).putBoolean("drive_retention_pending", true).apply()
        _driveLastBackupAt.value = timestamp
    }

    fun clearDriveRetentionPending(generation: Long): Boolean {
        if (driveSessionGeneration != generation || !driveConnected) return false
        preferences.edit().putBoolean("drive_retention_pending", false).apply()
        return true
    }

    fun clearDriveBackupState() {
        preferences.edit().putBoolean("drive_connected", false).putLong("drive_session_generation", driveSessionGeneration + 1)
            .putBoolean("drive_backup_enabled", false).putBoolean("drive_retention_pending", false)
            .putInt("drive_backup_interval_days", 0).putLong("drive_last_backup_at", 0L)
            .putLong("drive_last_data_updated_at", 0L).putInt("drive_last_duty_count", -1).apply()
        _driveLastBackupAt.value = 0L
    }

    fun wasReminderDelivered(key: String): Boolean = preferences.getStringSet(KEY_DELIVERED_REMINDERS, emptySet())?.contains(key) == true

    fun markReminderDelivered(key: String) {
        val delivered = preferences.getStringSet(KEY_DELIVERED_REMINDERS, emptySet()).orEmpty().toMutableSet()
        delivered += key
        preferences.edit().putStringSet(KEY_DELIVERED_REMINDERS, delivered.toList().takeLast(MAX_REMINDER_KEYS).toSet()).apply()
    }

    companion object {
        private val CALENDAR_CONFIG_LOCK = Any()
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
