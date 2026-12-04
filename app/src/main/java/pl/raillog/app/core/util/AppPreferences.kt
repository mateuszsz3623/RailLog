package pl.raillog.app.core.util

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.YearMonth

class AppPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("raillog_app_prefs", Context.MODE_PRIVATE)
    init {
        preferences.edit().remove("calendar_plan_enabled").remove("calendar_duties_enabled").apply()
    }
    private val _distanceEnabled = MutableStateFlow(readDistanceEnabled())
    val distanceEnabledFlow: StateFlow<Boolean> = _distanceEnabled.asStateFlow()
    private val _kilometerAmountsEnabled = MutableStateFlow(preferences.getBoolean(KEY_KILOMETER_AMOUNTS_ENABLED, false))
    val kilometerAmountsEnabledFlow: StateFlow<Boolean> = _kilometerAmountsEnabled.asStateFlow()
    private val _kilometerRateGrosz = MutableStateFlow(preferences.getLong(KEY_KILOMETER_RATE_GROSZ, 45L))
    val kilometerRateGroszFlow: StateFlow<Long> = _kilometerRateGrosz.asStateFlow()
    private val _workingTimeNormOverrides = MutableStateFlow(readWorkingTimeNormOverrides())
    val workingTimeNormOverridesFlow: StateFlow<Map<YearMonth, Int>> = _workingTimeNormOverrides.asStateFlow()
    private val _hiddenYearReview = MutableStateFlow(readHiddenYearReview())
    val hiddenYearReviewFlow: StateFlow<Int?> = _hiddenYearReview.asStateFlow()
    private val _driveLastBackupAt = MutableStateFlow(preferences.getLong("drive_last_backup_at", 0L))
    val driveLastBackupAtFlow: StateFlow<Long> = _driveLastBackupAt.asStateFlow()
    private val _planLinkSnapshot = MutableStateFlow(readPlanLinkSnapshot())
    val planLinkSnapshotFlow: StateFlow<PlanLinkSnapshot> = _planLinkSnapshot.asStateFlow()
    var calendarId: Long
        get() = synchronized(CALENDAR_CONFIG_LOCK) { preferences.getLong("calendar_id", -1L) }
        set(value) { synchronized(CALENDAR_CONFIG_LOCK) { preferences.edit().putLong("calendar_id", value).apply() } }

    data class PlanLinkSnapshot(val url: String, val generation: Long, val lastRefreshAt: Long, val candidateInProgress: Boolean)
    fun planLinkSnapshot(): PlanLinkSnapshot = readPlanLinkSnapshot()
    private fun readPlanLinkSnapshot(): PlanLinkSnapshot = synchronized(PLAN_LINK_LOCK) {
        PlanLinkSnapshot(preferences.getString(KEY_PLAN_LINK_URL, "").orEmpty(),
            preferences.getLong(KEY_PLAN_LINK_GENERATION, 0L), preferences.getLong(KEY_PLAN_LAST_REFRESH_AT, 0L),
            preferences.getBoolean(KEY_PLAN_LINK_CANDIDATE, false))
    }
    private fun publishPlanLinkSnapshot() { _planLinkSnapshot.value = readPlanLinkSnapshot() }
    fun beginPlanLinkChange(): Long = synchronized(PLAN_LINK_LOCK) {
        val next = preferences.getLong(KEY_PLAN_LINK_GENERATION, 0L) + 1L
        preferences.edit().putLong(KEY_PLAN_LINK_GENERATION, next).putBoolean(KEY_PLAN_LINK_CANDIDATE, true).apply()
        publishPlanLinkSnapshot()
        next
    }
    fun recoverInterruptedPlanLinkChange(): Boolean = synchronized(PLAN_LINK_LOCK) {
        if (!preferences.getBoolean(KEY_PLAN_LINK_CANDIDATE, false)) return@synchronized false
        val next = preferences.getLong(KEY_PLAN_LINK_GENERATION, 0L) + 1L
        preferences.edit().putLong(KEY_PLAN_LINK_GENERATION, next).putBoolean(KEY_PLAN_LINK_CANDIDATE, false).apply()
        publishPlanLinkSnapshot()
        true
    }
    fun invalidatePlanLinkRefresh(): Long = synchronized(PLAN_LINK_LOCK) {
        val next = preferences.getLong(KEY_PLAN_LINK_GENERATION, 0L) + 1L
        preferences.edit().putLong(KEY_PLAN_LINK_GENERATION, next).putBoolean(KEY_PLAN_LINK_CANDIDATE, false).apply()
        publishPlanLinkSnapshot()
        next
    }
    fun finishPlanLinkChange(generation: Long): Boolean = synchronized(PLAN_LINK_LOCK) {
        if (preferences.getLong(KEY_PLAN_LINK_GENERATION, 0L) != generation) return@synchronized false
        preferences.edit().putBoolean(KEY_PLAN_LINK_CANDIDATE, false).apply()
        publishPlanLinkSnapshot()
        true
    }
    fun isCurrentPlanLinkGeneration(generation: Long): Boolean = synchronized(PLAN_LINK_LOCK) {
        preferences.getLong(KEY_PLAN_LINK_GENERATION, 0L) == generation
    }
    fun isCurrentSavedPlanLink(url: String, generation: Long): Boolean = synchronized(PLAN_LINK_LOCK) {
        preferences.getLong(KEY_PLAN_LINK_GENERATION, 0L) == generation &&
            preferences.getString(KEY_PLAN_LINK_URL, "").orEmpty() == url &&
            !preferences.getBoolean(KEY_PLAN_LINK_CANDIDATE, false)
    }
    fun isCurrentPlanLinkCandidate(generation: Long): Boolean = synchronized(PLAN_LINK_LOCK) {
        preferences.getLong(KEY_PLAN_LINK_GENERATION, 0L) == generation &&
            preferences.getBoolean(KEY_PLAN_LINK_CANDIDATE, false)
    }
    fun savePlanLinkIfCurrent(url: String, generation: Long, refreshedAt: Long): Boolean = synchronized(PLAN_LINK_LOCK) {
        if (preferences.getLong(KEY_PLAN_LINK_GENERATION, 0L) != generation) return@synchronized false
        preferences.edit().putString(KEY_PLAN_LINK_URL, url).putLong(KEY_PLAN_LAST_REFRESH_AT, refreshedAt)
            .putBoolean(KEY_PLAN_LINK_CANDIDATE, false).apply()
        publishPlanLinkSnapshot()
        true
    }
    fun recordPlanLinkRefreshIfCurrent(url: String, generation: Long, refreshedAt: Long): Boolean = synchronized(PLAN_LINK_LOCK) {
        if (preferences.getLong(KEY_PLAN_LINK_GENERATION, 0L) != generation ||
            preferences.getBoolean(KEY_PLAN_LINK_CANDIDATE, false) ||
            preferences.getString(KEY_PLAN_LINK_URL, "").orEmpty() != url) return@synchronized false
        preferences.edit().putLong(KEY_PLAN_LAST_REFRESH_AT, refreshedAt).apply()
        publishPlanLinkSnapshot()
        true
    }
    fun disconnectPlanLink() = synchronized(PLAN_LINK_LOCK) {
        val next = preferences.getLong(KEY_PLAN_LINK_GENERATION, 0L) + 1L
        preferences.edit().remove(KEY_PLAN_LINK_URL).putLong(KEY_PLAN_LINK_GENERATION, next)
            .putLong(KEY_PLAN_LAST_REFRESH_AT, 0L).putBoolean(KEY_PLAN_LINK_CANDIDATE, false).apply()
        publishPlanLinkSnapshot()
    }

    private val driveLastBackupListener = SharedPreferences.OnSharedPreferenceChangeListener { shared, key ->
            if (key == "drive_last_backup_at") _driveLastBackupAt.value = shared.getLong(key, 0L)
    }

    private val planLinkListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key in setOf(KEY_PLAN_LINK_URL, KEY_PLAN_LINK_GENERATION, KEY_PLAN_LAST_REFRESH_AT, KEY_PLAN_LINK_CANDIDATE)) {
            publishPlanLinkSnapshot()
        }
    }

    private val widgetPreferencesListener = SharedPreferences.OnSharedPreferenceChangeListener { shared, key ->
        when {
            key == KEY_DISTANCE_ENABLED -> _distanceEnabled.value = shared.getBoolean(key, DEFAULT_DISTANCE_ENABLED)
            key == KEY_KILOMETER_AMOUNTS_ENABLED -> _kilometerAmountsEnabled.value = shared.getBoolean(key, false)
            key == KEY_KILOMETER_RATE_GROSZ -> _kilometerRateGrosz.value = shared.getLong(key, 45L)
            key?.startsWith(KEY_CUSTOM_WORKING_NORM_PREFIX) == true -> _workingTimeNormOverrides.value = readWorkingTimeNormOverrides()
        }
    }

    init {
        preferences.registerOnSharedPreferenceChangeListener(driveLastBackupListener)
        preferences.registerOnSharedPreferenceChangeListener(planLinkListener)
        preferences.registerOnSharedPreferenceChangeListener(widgetPreferencesListener)
    }

    var distanceEnabled: Boolean
        get() = readDistanceEnabled()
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

    private fun readDistanceEnabled(): Boolean =
        preferences.getBoolean(KEY_DISTANCE_ENABLED, DEFAULT_DISTANCE_ENABLED)

    var onboardingDone: Boolean
        get() = preferences.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) { preferences.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply() }

    fun firstLaunchAt(now: Long = System.currentTimeMillis()): Long = synchronized(FIRST_LAUNCH_LOCK) {
        preferences.getLong(KEY_FIRST_LAUNCH_AT, 0L).takeIf { it > 0L } ?: now.also {
            preferences.edit().putLong(KEY_FIRST_LAUNCH_AT, it).commit()
        }
    }
    var kilometerAmountsEnabled: Boolean
        get() = preferences.getBoolean(KEY_KILOMETER_AMOUNTS_ENABLED, false)
        set(value) { preferences.edit().putBoolean(KEY_KILOMETER_AMOUNTS_ENABLED, value).apply(); _kilometerAmountsEnabled.value = value }
    var kilometerRateGrosz: Long
        get() = preferences.getLong(KEY_KILOMETER_RATE_GROSZ, 45L)
        set(value) { require(value > 0); preferences.edit().putLong(KEY_KILOMETER_RATE_GROSZ, value).apply(); _kilometerRateGrosz.value = value }

    fun customWorkingTimeNormMinutes(month: YearMonth): Int? {
        val value = preferences.getInt(workingTimeNormKey(month), NO_CUSTOM_WORKING_NORM)
        return value.takeUnless { it == NO_CUSTOM_WORKING_NORM }
    }

    fun workingTimeNormMinutes(month: YearMonth): Int =
        WorkingTimeNorm.resolveMinutes(month, customWorkingTimeNormMinutes(month))

    fun setCustomWorkingTimeNormMinutes(month: YearMonth, minutes: Int) {
        require(minutes in 0..(month.lengthOfMonth() * 24 * 60))
        synchronized(WORKING_NORM_LOCK) {
            preferences.edit().putInt(workingTimeNormKey(month), minutes).apply()
            _workingTimeNormOverrides.value = _workingTimeNormOverrides.value + (month to minutes)
        }
    }

    fun restoreDefaultWorkingTimeNorm(month: YearMonth) {
        synchronized(WORKING_NORM_LOCK) {
            preferences.edit().remove(workingTimeNormKey(month)).apply()
            _workingTimeNormOverrides.value = _workingTimeNormOverrides.value - month
        }
    }

    private fun readWorkingTimeNormOverrides(): Map<YearMonth, Int> =
        preferences.all.entries.mapNotNull { (key, value) ->
            if (!key.startsWith(KEY_CUSTOM_WORKING_NORM_PREFIX)) return@mapNotNull null
            val month = runCatching { YearMonth.parse(key.removePrefix(KEY_CUSTOM_WORKING_NORM_PREFIX)) }.getOrNull() ?: return@mapNotNull null
            val minutes = value as? Int ?: return@mapNotNull null
            minutes.takeIf { it in 0..(month.lengthOfMonth() * 24 * 60) }?.let { month to it }
        }.toMap()

    private fun workingTimeNormKey(month: YearMonth) = KEY_CUSTOM_WORKING_NORM_PREFIX + month

    var reviewLastAskedAt: Long
        get() = preferences.getLong(KEY_REVIEW_LAST_ASKED_AT, 0L)
        set(value) { preferences.edit().putLong(KEY_REVIEW_LAST_ASKED_AT, value).apply() }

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
    var monthlyReportPersonName: String
        get() = preferences.getString(KEY_MONTHLY_REPORT_PERSON_NAME, "").orEmpty()
        set(value) { preferences.edit().putString(KEY_MONTHLY_REPORT_PERSON_NAME, value.take(120)).apply() }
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
        private const val KEY_FIRST_LAUNCH_AT = "first_launch_at"
        private const val KEY_REVIEW_LAST_ASKED_AT = "review_last_asked_at"
        private val FIRST_LAUNCH_LOCK = Any()
        private val CALENDAR_CONFIG_LOCK = Any()
        private val PLAN_LINK_LOCK = Any()
        private const val KEY_PLAN_LINK_URL = "plan_link_url"
        private const val KEY_PLAN_LINK_GENERATION = "plan_link_generation"
        private const val KEY_PLAN_LAST_REFRESH_AT = "plan_link_last_refresh_at"
        private const val KEY_PLAN_LINK_CANDIDATE = "plan_link_candidate_in_progress"
        private const val KEY_DELIVERED_REMINDERS = "delivered_reminder_notifications"
        private const val MAX_REMINDER_KEYS = 50
        private const val KEY_AFTER_DUTY_REMINDER = "after_duty_reminder"
        private const val KEY_DAILY_REMINDER = "daily_reminder"
        private const val KEY_DAILY_TIME = "daily_reminder_time"
        private const val KEY_MONTHLY_REPORT_PERSON_NAME = "monthly_report_person_name"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_DISTANCE_ENABLED = "distance_enabled"
        private const val KEY_KILOMETER_AMOUNTS_ENABLED = "kilometer_amounts_enabled"
        private const val KEY_KILOMETER_RATE_GROSZ = "kilometer_rate_grosz"
        private const val KEY_CUSTOM_WORKING_NORM_PREFIX = "custom_working_norm_"
        private const val NO_CUSTOM_WORKING_NORM = Int.MIN_VALUE
        private val WORKING_NORM_LOCK = Any()
        private const val DEFAULT_DISTANCE_ENABLED = true
        private const val KEY_HIDDEN_YEAR_REVIEW = "hidden_year_review"
        private const val NO_HIDDEN_YEAR_REVIEW = Int.MIN_VALUE
    }
}

internal fun shouldShowOnboarding(onboardingDone: Boolean, hasDuties: Boolean): Boolean =
    !onboardingDone && !hasDuties
