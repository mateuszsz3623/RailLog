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

    companion object {
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_DISTANCE_ENABLED = "distance_enabled"
    }
}

internal fun shouldShowOnboarding(onboardingDone: Boolean, hasDuties: Boolean): Boolean =
    !onboardingDone && !hasDuties
