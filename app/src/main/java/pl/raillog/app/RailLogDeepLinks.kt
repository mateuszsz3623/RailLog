package pl.raillog.app

import android.content.Intent
import android.os.Build
import android.os.Bundle

internal object RailLogDeepLinks {
    private const val KEY_PENDING_INTENT = "pending_deep_link"

    fun isSupported(intent: Intent): Boolean {
        val uri = intent.data ?: return false
        return intent.action == Intent.ACTION_VIEW && uri.scheme == "raillog" &&
            uri.host in setOf("new", "calendar", "statistics")
    }

    fun readInitialIntent(savedInstanceState: Bundle?, launchIntent: Intent): Intent? {
        if (savedInstanceState == null) return launchIntent.takeIf(::isSupported)
        return savedInstanceState.getParcelableIntent(KEY_PENDING_INTENT)
    }

    fun savePendingIntent(outState: Bundle, pendingIntent: Intent?) {
        if (pendingIntent != null && isSupported(pendingIntent)) {
            outState.putParcelable(KEY_PENDING_INTENT, pendingIntent)
        } else {
            outState.remove(KEY_PENDING_INTENT)
        }
    }

    @Suppress("DEPRECATION")
    private fun Bundle.getParcelableIntent(key: String): Intent? =
        if (Build.VERSION.SDK_INT >= 33) getParcelable(key, Intent::class.java) else getParcelable(key)
}
