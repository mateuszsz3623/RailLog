package pl.raillog.app

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import pl.raillog.app.core.designsystem.RailLogTheme
import pl.raillog.app.core.designsystem.ThemePreferences
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.presentation.navigation.RailLogNavHost
import pl.raillog.app.core.play.PlayServicesCoordinator
import pl.raillog.app.core.play.UpdatePrompt

class MainActivity : ComponentActivity() {
    private lateinit var playCoordinator: PlayServicesCoordinator
    private lateinit var updateLauncher: ActivityResultLauncher<IntentSenderRequest>
    private var deepLinkIntent by mutableStateOf<Intent?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (RailLogDeepLinks.isSupported(intent)) {
            setIntent(Intent())
            deepLinkIntent = intent
        } else {
            setIntent(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        updateLauncher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (::playCoordinator.isInitialized) playCoordinator.onUpdateResult(result)
        }
        deepLinkIntent = RailLogDeepLinks.readInitialIntent(savedInstanceState, intent)
        if (deepLinkIntent != null) setIntent(Intent())
        enableEdgeToEdge()

        (application as RailLogApplication).requestReminderRefresh()

        val repository = (application as RailLogApplication).dutyRepository
        val planRepository = (application as RailLogApplication).planRepository
        val themePreferences = ThemePreferences(this)
        val appPreferences = AppPreferences(this)
        appPreferences.firstLaunchAt()
        playCoordinator = PlayServicesCoordinator(this, appPreferences)

        setContent {
            val themeMode by themePreferences.themeMode.collectAsState()
            val updatePrompt by playCoordinator.updatePrompt.collectAsState()

            RailLogTheme(themeMode = themeMode) {
                RailLogNavHost(
                    repository = repository,
                    planRepository = planRepository,
                    themeMode = themeMode,
                    appPreferences = appPreferences,
                    deepLinkIntent = deepLinkIntent,
                    onDeepLinkHandled = { deepLinkIntent = null },
                    onThemeModeChanged = { newMode ->
                        themePreferences.setThemeMode(newMode)
                    },
                    onDutySaved = { dutyCount -> playCoordinator.requestReview(this@MainActivity, dutyCount) },
                    updatePrompt = updatePrompt,
                    onUpdateAction = { prompt ->
                        if (prompt == UpdatePrompt.Available) playCoordinator.startUpdate(updateLauncher)
                        else playCoordinator.completeUpdate()
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (::playCoordinator.isInitialized) playCoordinator.onStart()
    }

    override fun onStop() {
        if (::playCoordinator.isInitialized) playCoordinator.onStop()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        RailLogDeepLinks.savePendingIntent(outState, deepLinkIntent)
        super.onSaveInstanceState(outState)
    }
}
