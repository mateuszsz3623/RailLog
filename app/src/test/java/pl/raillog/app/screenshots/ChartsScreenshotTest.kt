package pl.raillog.app.screenshots

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pl.raillog.app.core.designsystem.RailLogTheme
import pl.raillog.app.core.designsystem.component.charts.BarChart
import pl.raillog.app.core.designsystem.component.charts.BarEntry
import pl.raillog.app.core.designsystem.component.charts.RingGauge
import pl.raillog.app.core.designsystem.component.charts.Sparkline
import pl.raillog.app.core.designsystem.component.charts.YearHeatmap
import java.io.File
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ChartsScreenshotTest {
    @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()
    private var dark by mutableStateOf(false)

    @Test
    fun rendersChartsInLightAndDarkThemes() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            val isDark = dark
            RailLogTheme(darkTheme = isDark) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Statystyki roczne", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                        Text("Czas służb", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        BarChart(
                            bars = listOf(
                                BarEntry("STY", 42f, 8f), BarEntry("LUT", 58f, 14f),
                                BarEntry("MAR", 36f, 3f), BarEntry("KWI", 72f, 20f), BarEntry("MAJ", 51f, 11f)
                            ),
                            Modifier.fillMaxWidth().size(300.dp, 160.dp)
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            RingGauge(.72f, "72%", "cel roczny", Modifier.size(152.dp))
                        }
                        Text("Aktywność", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        YearHeatmap(
                            2024,
                            mapOf(
                                LocalDate.of(2024, 1, 1) to 1,
                                LocalDate.of(2024, 1, 2) to 2,
                                LocalDate.of(2024, 1, 3) to 3,
                                LocalDate.of(2024, 1, 4) to 4,
                                LocalDate.of(2024, 1, 5) to 5,
                                LocalDate.of(2024, 2, 29) to 5,
                                LocalDate.of(2024, 6, 12) to 3,
                                LocalDate.of(2024, 12, 31) to 4
                            ),
                            Modifier.fillMaxWidth()
                        )
                        Text("Trend nadgodzin", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Sparkline(listOf(8f, 12f, 9f, 17f, 14f, 23f, 19f), Modifier.fillMaxWidth())
                    }
                }
            }
        }
        for (isDark in listOf(false, true)) {
            composeRule.runOnUiThread { dark = isDark }
            composeRule.waitForIdle()
            composeRule.mainClock.advanceTimeBy(1_100)
            composeRule.waitForIdle()
            composeRule.onNodeWithContentDescription("Wykres słupkowy: STY: 42, LUT: 58, MAR: 36, KWI: 72, MAJ: 51").assertExists()
            composeRule.onNodeWithContentDescription("cel roczny: 72%, 72%").assertExists()
            composeRule.onNodeWithContentDescription("Aktywność w roku 2024: 8 dni, łączna wartość 27").assertExists()
            composeRule.onNodeWithContentDescription("Wykres liniowy: 7 wartości, od 8.0 do 19.0").assertExists()
            composeRule.onRoot().captureRoboImage(outputFile(isDark).absolutePath)
        }
    }

    @Test
    fun chartEdgeCasesRemainSafeAndAccessible() {
        composeRule.setContent {
            RailLogTheme(darkTheme = false) {
                Column {
                    BarChart(emptyList(), Modifier.size(200.dp, 80.dp))
                    BarChart(listOf(BarEntry("NEG", -4f, 7f), BarEntry("NAN", Float.NaN, Float.POSITIVE_INFINITY)), Modifier.size(200.dp, 80.dp))
                    RingGauge(-1f, "0%", "minimum", Modifier.size(120.dp))
                    RingGauge(2f, "100%", "maximum", Modifier.size(120.dp))
                    RingGauge(Float.NaN, "0%", "not a number", Modifier.size(120.dp))
                    YearHeatmap(2024, mapOf(LocalDate.of(2024, 2, 29) to 2, LocalDate.of(2024, 12, 31) to 3, LocalDate.of(2023, 12, 31) to 99), Modifier.size(360.dp, 128.dp))
                    Sparkline(emptyList(), Modifier.size(200.dp, 64.dp))
                    Sparkline(listOf(4f), Modifier.size(200.dp, 64.dp))
                    Sparkline(listOf(5f, 5f, 5f), Modifier.size(200.dp, 64.dp))
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Wykres słupkowy, brak danych").assertExists()
        composeRule.onNodeWithContentDescription("minimum: 0%, 0%").assertExists()
        composeRule.onNodeWithContentDescription("maximum: 100%, 100%").assertExists()
        composeRule.onNodeWithContentDescription("not a number: 0%, 0%").assertExists()
        composeRule.onNodeWithContentDescription("Aktywność w roku 2024: 2 dni, łączna wartość 5").assertExists()
        composeRule.onNodeWithContentDescription("Wykres liniowy, brak danych").assertExists()
        composeRule.onNodeWithContentDescription("Wykres liniowy: 1 wartości, od 4.0 do 4.0").assertExists()
        composeRule.onNodeWithContentDescription("Wykres liniowy: 3 wartości, od 5.0 do 5.0").assertExists()
    }

    private fun outputFile(isDark: Boolean): File {
        val cwd = File(System.getProperty("user.dir"))
        val app = if (cwd.name == "app") cwd else File(cwd, "app")
        return File(app, "build/outputs/roborazzi/charts_${if (isDark) "dark" else "light"}.png")
            .apply { parentFile?.mkdirs() }
    }
}
