package pl.raillog.app.screenshots

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pl.raillog.app.core.designsystem.RailLogTheme
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class DesignSystemScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var request by mutableStateOf(CaptureRequest(DesignScene.PALETTE, dark = false))

    @Test
    fun capturesPaletteDialogAndDatePickerInBothThemes() {
        composeRule.setContent {
            val capture = request
            RailLogTheme(darkTheme = capture.dark) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    when (capture.scene) {
                        DesignScene.PALETTE -> PaletteScreen()
                        DesignScene.ALERT_DIALOG -> AlertDialog(
                            onDismissRequest = {},
                            title = { Text("Usuń służbę?") },
                            text = { Text("Tej operacji nie można cofnąć.") },
                            confirmButton = { TextButton(onClick = {}) { Text("Usuń") } },
                            dismissButton = { TextButton(onClick = {}) { Text("Anuluj") } }
                        )
                        DesignScene.DATE_PICKER -> {
                            val state = rememberDatePickerState(
                                initialSelectedDateMillis = LocalDate.of(2026, 12, 15)
                                    .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                            )
                            DatePickerDialog(
                                onDismissRequest = {},
                                confirmButton = { TextButton(onClick = {}) { Text("OK") } },
                                dismissButton = { TextButton(onClick = {}) { Text("Anuluj") } }
                            ) {
                                DatePicker(state = state, showModeToggle = false)
                            }
                        }
                    }
                }
            }
        }

        for (scene in DesignScene.entries) {
            for (dark in listOf(false, true)) {
                composeRule.runOnUiThread { request = CaptureRequest(scene, dark) }
                composeRule.waitForIdle()
                val target = when (scene) {
                    DesignScene.PALETTE -> "RailLog · paleta"
                    DesignScene.ALERT_DIALOG -> "Usuń służbę?"
                    DesignScene.DATE_PICKER -> null
                }
                if (target != null) composeRule.onNodeWithText(target, useUnmergedTree = true).assertExists()
                composeRule.onRoot().captureRoboImage(outputFile(scene, dark).absolutePath)
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun PaletteScreen() {
        val colors = MaterialTheme.colorScheme
        val swatches = listOf(
            PaletteSwatch("Primary · Griffin Red", colors.primary, colors.onPrimary),
            PaletteSwatch("Primary container", colors.primaryContainer, colors.onPrimaryContainer),
            PaletteSwatch("Secondary · Pantograph Amber", colors.secondary, colors.onSecondary),
            PaletteSwatch("Tertiary · Signal Green", colors.tertiary, colors.onTertiary),
            PaletteSwatch("Background", colors.background, colors.onBackground),
            PaletteSwatch("Surface", colors.surface, colors.onSurface),
            PaletteSwatch("Surface low", colors.surfaceContainerLow, colors.onSurface),
            PaletteSwatch("Surface container", colors.surfaceContainer, colors.onSurface),
            PaletteSwatch("Surface high", colors.surfaceContainerHigh, colors.onSurface),
            PaletteSwatch("Surface highest", colors.surfaceContainerHighest, colors.onSurface),
            PaletteSwatch("Error", colors.error, colors.onError),
            PaletteSwatch("Outline", colors.outline, colors.onBackground)
        )
        Column(
            modifier = Modifier.fillMaxSize().background(colors.background).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("RailLog · paleta", style = MaterialTheme.typography.headlineSmall, color = colors.onBackground)
            swatches.forEach { (label, color, contentColor) ->
                Row(
                    modifier = Modifier.fillMaxWidth().background(color, RoundedCornerShape(8.dp)).padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, color = contentColor)
                    Text("#${(color.toArgb() and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()}", color = contentColor)
                }
            }
        }
    }

    private data class PaletteSwatch(val label: String, val color: Color, val contentColor: Color)

    private fun outputFile(scene: DesignScene, dark: Boolean): File {
        val app = File(System.getProperty("user.dir")).let { if (it.name == "app") it else File(it, "app") }
        return File(app, "build/outputs/roborazzi/design_${scene.fileName}_${if (dark) "dark" else "light"}.png")
            .apply { parentFile?.mkdirs() }
    }

    private data class CaptureRequest(val scene: DesignScene, val dark: Boolean)

    private enum class DesignScene(val fileName: String) {
        PALETTE("palette"), ALERT_DIALOG("alert_dialog"), DATE_PICKER("date_picker")
    }
}
