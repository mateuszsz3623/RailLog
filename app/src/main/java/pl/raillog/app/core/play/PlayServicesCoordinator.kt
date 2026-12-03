package pl.raillog.app.core.play

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.Lifecycle
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import pl.raillog.app.core.util.AppPreferences

enum class UpdatePrompt(val message: String, val action: String) {
    Available("Dostępna nowa wersja", "Pobierz"),
    Ready("Gotowe", "Uruchom ponownie")
}

class PlayServicesCoordinator(
    private val context: Context,
    private val preferences: AppPreferences
) {
    private val isPlayInstall = isInstalledFromPlay(context)
    private val updateManager: AppUpdateManager? = if (isPlayInstall) {
        runCatching { AppUpdateManagerFactory.create(context) }.getOrNull()
    } else {
        null
    }
    private val reviewMutex = Mutex()
    private val _updatePrompt = MutableStateFlow<UpdatePrompt?>(null)
    val updatePrompt: StateFlow<UpdatePrompt?> = _updatePrompt.asStateFlow()

    private var appUpdateInfo: AppUpdateInfo? = null
    private var readySeen = false
    private var updateCanceled = false
    private var updateStarted = false
    private var listenerRegistered = false

    private val updateListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            readySeen = true
            _updatePrompt.value = UpdatePrompt.Ready
        }
    }

    fun onStart() {
        val manager = updateManager ?: return
        try {
            if (!listenerRegistered) {
                manager.registerListener(updateListener)
                listenerRegistered = true
            }
            if (readySeen && _updatePrompt.value == UpdatePrompt.Ready) {
                _updatePrompt.value = null
            }
            manager.appUpdateInfo
                .addOnSuccessListener { result ->
                    appUpdateInfo = result
                    when {
                        readySeen || result.installStatus() == InstallStatus.DOWNLOADED -> {
                            readySeen = true
                            _updatePrompt.value = UpdatePrompt.Ready
                        }
                        !updateCanceled && !updateStarted &&
                            result.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                            result.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> {
                            _updatePrompt.value = UpdatePrompt.Available
                        }
                        _updatePrompt.value != UpdatePrompt.Ready -> _updatePrompt.value = null
                    }
                }
                .addOnFailureListener {
                    if (_updatePrompt.value != UpdatePrompt.Ready) _updatePrompt.value = null
                }
        } catch (_: Exception) {
            if (_updatePrompt.value != UpdatePrompt.Ready) _updatePrompt.value = null
        }
    }

    fun onStop() {
        val manager = updateManager ?: return
        if (listenerRegistered) runCatching { manager.unregisterListener(updateListener) }
        listenerRegistered = false
    }

    suspend fun requestReview(
        activity: ComponentActivity,
        dutyCount: suspend () -> Int
    ) = reviewMutex.withLock {
        if (!isPlayInstall || !isResumed(activity)) return@withLock
        val firstLaunchAt = preferences.firstLaunchAt()
        val lastAskedAt = preferences.reviewLastAskedAt
        if (!ReviewPromptPolicy.isTimeEligible(firstLaunchAt, lastAskedAt, System.currentTimeMillis())) {
            return@withLock
        }
        try {
            val count = dutyCount()
            if (!ReviewPromptPolicy.shouldAsk(count, firstLaunchAt, lastAskedAt, System.currentTimeMillis()) ||
                !isResumed(activity)
            ) return@withLock

            val manager = ReviewManagerFactory.create(context)
            val reviewInfo = manager.requestReviewFlow().await()
            if (!isResumed(activity)) return@withLock
            val launchTask = manager.launchReviewFlow(activity, reviewInfo)
            preferences.reviewLastAskedAt = System.currentTimeMillis()
            launchTask.await()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Play review must not affect normal app flow.
        }
    }

    fun startUpdate(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        val manager = updateManager ?: return
        val info = appUpdateInfo ?: return
        updateStarted = true
        _updatePrompt.value = null
        try {
            val started = manager.startUpdateFlowForResult(
                info,
                launcher,
                AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build()
            )
            if (!started) {
                updateCanceled = true
                updateStarted = false
            }
        } catch (_: Exception) {
            updateCanceled = true
            updateStarted = false
        }
    }

    fun onUpdateResult(result: ActivityResult) {
        if (result.resultCode != Activity.RESULT_OK && !readySeen) {
            updateCanceled = true
            updateStarted = false
            _updatePrompt.value = null
        }
    }

    fun completeUpdate() {
        val manager = updateManager ?: return
        _updatePrompt.value = null
        try {
            manager.completeUpdate().addOnFailureListener {
                if (readySeen) _updatePrompt.value = UpdatePrompt.Ready
            }
        } catch (_: Exception) {
            if (readySeen) _updatePrompt.value = UpdatePrompt.Ready
        }
    }

    private fun isResumed(activity: ComponentActivity): Boolean =
        !activity.isFinishing && !activity.isDestroyed &&
            activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

    companion object {
        fun isInstalledFromPlay(context: Context): Boolean = try {
            if (Build.VERSION.SDK_INT >= 30) {
                context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName == "com.android.vending"
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getInstallerPackageName(context.packageName) == "com.android.vending"
            }
        } catch (_: Exception) {
            false
        }
    }
}
