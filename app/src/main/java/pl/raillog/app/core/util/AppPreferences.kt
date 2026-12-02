package pl.raillog.app.core.util

import android.content.Context

class AppPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("raillog_app_prefs", Context.MODE_PRIVATE)

    var onboardingDone: Boolean
        get() = preferences.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) { preferences.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply() }

    companion object {
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
    }
}

internal fun shouldShowOnboarding(onboardingDone: Boolean, hasDuties: Boolean): Boolean =
    !onboardingDone && !hasDuties
