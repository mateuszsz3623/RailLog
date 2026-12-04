package pl.raillog.app.screenshots

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pl.raillog.app.core.designsystem.RailLogTheme
import pl.raillog.app.core.designsystem.component.AnimatedCounter
import pl.raillog.app.core.designsystem.component.EmptyState
import pl.raillog.app.core.designsystem.component.EmptyStateAction
import pl.raillog.app.core.designsystem.component.HeroCard
import pl.raillog.app.core.designsystem.component.RailLogSnackbarHost
import pl.raillog.app.core.designsystem.component.Skeleton
import pl.raillog.app.core.designsystem.component.SkeletonCard
import pl.raillog.app.core.designsystem.component.pressScale
import pl.raillog.app.core.designsystem.component.illustrations.CalendarIllustration
import pl.raillog.app.core.designsystem.component.illustrations.ChartIllustration
import pl.raillog.app.core.designsystem.component.illustrations.RailsIllustration
import java.io.File
import java.text.NumberFormat
import java.util.Locale

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ComponentsScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var request by mutableStateOf(CaptureRequest(ComponentsScene.SHOWCASE, dark = false))

    @Test
    fun rendersPremiumComponentsInLightAndDarkThemes() {
        var scaleButtonClicks = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            val capture = request
            RailLogTheme(darkTheme = capture.dark) {
                val snackbarState = remember { SnackbarHostState() }
                LaunchedEffect(capture.scene) {
                    if (capture.scene == ComponentsScene.EMPTY_AND_SNACKBAR) {
                        snackbarState.showSnackbar(
                            message = "Służba została zapisana",
                            actionLabel = "COFNIJ",
                            withDismissAction = true,
                            duration = SnackbarDuration.Indefinite
                        )
                    }
                }
                Scaffold(
                    snackbarHost = { RailLogSnackbarHost(snackbarState) },
                    containerColor = MaterialTheme.colorScheme.background
                ) { padding ->
                    when (capture.scene) {
                        ComponentsScene.SHOWCASE -> Showcase(
                            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
                            onScaleButtonClick = { scaleButtonClicks++ }
                        )
                        ComponentsScene.EMPTY_AND_SNACKBAR -> EmptyState(
                            illustration = { RailsIllustration(Modifier.size(132.dp, 94.dp)) },
                            title = "Brak zapisanych służb",
                            message = "Dodaj pierwszą służbę, aby rozpocząć prowadzenie historii.",
                            primaryAction = EmptyStateAction("Dodaj służbę") {},
                            secondaryAction = EmptyStateAction("Wróć") {},
                            modifier = Modifier.fillMaxSize().padding(padding)
                        )
                    }
                }
            }
        }

        for (scene in ComponentsScene.entries) {
            for (dark in listOf(false, true)) {
                composeRule.runOnUiThread { request = CaptureRequest(scene, dark) }
                composeRule.waitForIdle()
                composeRule.mainClock.advanceTimeBy(1_100)
                composeRule.waitForIdle()
                if (scene == ComponentsScene.SHOWCASE) {
                    val integerDescription = "${NumberFormat.getIntegerInstance(Locale.forLanguageTag("pl-PL")).format(1742)} min"
                    composeRule.onNodeWithContentDescription(integerDescription).assertExists()
                    composeRule.onNodeWithContentDescription("12:45 h").assertExists()
                } else {
                    composeRule.onNodeWithText("COFNIJ").assertExists()
                    composeRule.onNodeWithText("Brak zapisanych służb").assertExists()
                }
                composeRule.onRoot().captureRoboImage(outputFile(scene, dark).absolutePath)
                if (scene == ComponentsScene.SHOWCASE) {
                    val clicksBefore = scaleButtonClicks
                    composeRule.onNodeWithText("Akcja ze skalowaniem").performTouchInput { click() }
                    assertEquals(clicksBefore + 1, scaleButtonClicks)
                    composeRule.mainClock.advanceTimeBy(600)
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun Showcase(modifier: Modifier = Modifier, onScaleButtonClick: () -> Unit) {
        Column(
            modifier = modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Komponenty premium", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            HeroCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ostatnia służba", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.Bottom) {
                        AnimatedCounter(value = 1742, suffix = " min", textStyle = MaterialTheme.typography.titleLarge)
                        AnimatedCounter(value = "12:45", suffix = " h", textStyle = MaterialTheme.typography.titleLarge)
                    }
                }
            }
            Skeleton(Modifier.fillMaxWidth(0.65f).height(14.dp))
            SkeletonCard(modifier = Modifier.fillMaxWidth(), lines = 2)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                RailsIllustration(Modifier.size(98.dp, 76.dp))
                CalendarIllustration(Modifier.size(80.dp, 76.dp))
                ChartIllustration(Modifier.size(98.dp, 76.dp))
            }
            Button(onClick = onScaleButtonClick, modifier = Modifier.fillMaxWidth().pressScale()) { Text("Akcja ze skalowaniem") }
        }
    }

    private fun outputFile(scene: ComponentsScene, dark: Boolean): File {
        val workingDirectory = File(System.getProperty("user.dir"))
        val app = if (workingDirectory.name == "app") workingDirectory else File(workingDirectory, "app")
        return File(app, "build/outputs/roborazzi/components_${scene.fileName}_${if (dark) "dark" else "light"}.png")
            .apply { parentFile?.mkdirs() }
    }

    private data class CaptureRequest(val scene: ComponentsScene, val dark: Boolean)

    private enum class ComponentsScene(val fileName: String) {
        SHOWCASE("showcase"), EMPTY_AND_SNACKBAR("empty_snackbar")
    }
}
