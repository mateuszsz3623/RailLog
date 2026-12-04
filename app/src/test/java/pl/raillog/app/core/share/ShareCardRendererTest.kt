package pl.raillog.app.core.share

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pl.raillog.app.core.designsystem.RailLogTheme
import pl.raillog.app.domain.distance.DistanceTotals
import pl.raillog.app.domain.insights.YearInReviewCalculator
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import pl.raillog.app.domain.model.SeriesStatItem
import pl.raillog.app.domain.model.StatisticsData
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ShareCardRendererTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var exportCase by mutableStateOf<ExportCase?>(null)
    private var exportResult by mutableStateOf<Result<File>?>(null)

    @Test
    fun exportsYearAndMonthCardsAtExactPixelsAndSharesReadablePngUris() {
        val yearDuty = demoDuty()
        val review = YearInReviewCalculator.calculate(listOf(yearDuty), 2025)
        val statistics = StatisticsData(
            totalDuties = 3,
            totalWorkedMinutes = 2300 * 60 + 45,
            totalOvertimeMinutes = 75,
            seriesRanking = listOf(SeriesStatItem("ED160", 2, 0.67f)),
            totalKilometers = DistanceTotals.total(listOf(yearDuty)).kilometers
        )
        val sampleContents = listOf(
            "year" to yearShareCardContent(2025, 6, review, distanceEnabled = true),
            "month" to monthShareCardContent(YearMonth.of(2025, 1), statistics, distanceEnabled = true)
        )
        assertPrivacyAndDistanceConditions(review, yearDuty, statistics, sampleContents)

        composeRule.setContent {
            val current = exportCase
            if (current != null) {
                CompositionLocalProvider(
                    LocalDensity provides Density(current.density, current.fontScale)
                ) {
                    RailLogTheme(darkTheme = current.darkTheme) {
                        ShareCardRenderer(
                            content = current.content,
                            format = current.format,
                            onExported = { result -> exportResult = result }
                        )
                    }
                }
            }
        }

        val captureCases = listOf(
            ExportCase(sampleContents[0].second, ShareCardFormat.STORY, 1f, 1f, false, "year_story"),
            ExportCase(sampleContents[0].second, ShareCardFormat.SQUARE, 2.75f, 1.3f, true, "year_square"),
            ExportCase(sampleContents[1].second, ShareCardFormat.STORY, 3.5f, 1.2f, true, "month_story"),
            ExportCase(sampleContents[1].second, ShareCardFormat.SQUARE, 4f, 1.3f, false, "month_square")
        )
        var recipientUri: Uri? = null
        captureCases.forEach { captureCase ->
            composeRule.runOnUiThread {
                exportResult = null
                exportCase = captureCase
            }
            composeRule.waitForIdle()
            composeRule.waitUntil(20_000) {
                val decor = composeRule.activity.window.decorView
                decor.width > 0 && decor.height > 0
            }
            composeRule.runOnUiThread {
                val decor = composeRule.activity.window.decorView
                val frame = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
                decor.draw(Canvas(frame))
                frame.recycle()
            }
            composeRule.waitUntil(20_000) { exportResult != null }
            val file = exportResult!!.getOrThrow()
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            assertNotNull("PNG dekoduje się: ${file.name}", bitmap)
            assertEquals(captureCase.format.widthPx, bitmap.width)
            assertEquals(captureCase.format.heightPx, bitmap.height)
            bitmap.recycle()
            assertTrue(file.parentFile?.canonicalFile == File(file.parentFile!!.parentFile, "share").canonicalFile)
            saveScreenshotCopy(file, captureCase.outputName)

            if (recipientUri == null) {
                val context = ApplicationProvider.getApplicationContext<Application>()
                val shareIntent = createShareCardIntent(context, file)
                assertEquals(Intent.ACTION_SEND, shareIntent.action)
                assertEquals("image/png", shareIntent.type)
                assertTrue(shareIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
                recipientUri = shareIntent.getParcelableExtra(Intent.EXTRA_STREAM)
                assertNotNull(recipientUri)
                assertEquals(recipientUri, shareIntent.clipData?.getItemAt(0)?.uri)
                val recipientBytes = context.contentResolver.openInputStream(recipientUri!!)?.use { it.readBytes() }
                assertTrue(recipientBytes?.isNotEmpty() == true)
            }
        }
    }

    private fun assertPrivacyAndDistanceConditions(
        review: pl.raillog.app.domain.insights.YearInReview,
        duty: Duty,
        statistics: StatisticsData,
        sampleContents: List<Pair<String, ShareCardContent>>
    ) {
        val unsafeValues = listOf(
            "TAJNA_NOTATKA",
            duty.vehicleNumber.orEmpty(),
            duty.legs.first().trainNumber,
            duty.date.toString(),
            duty.id.toString()
        )
        sampleContents.forEach { (_, content) ->
            val exportedText = buildString {
                append(content.title)
                append(content.period)
                content.metrics.forEach { append(it.label).append(it.value) }
            }
            unsafeValues.filter { it.isNotBlank() }.forEach { unsafeValue ->
                assertFalse("Nie eksportuj wartości szczegółowej: $unsafeValue", exportedText.contains(unsafeValue))
            }
        }
        assertTrue(review.kilometers != null)
        assertTrue(yearShareCardContent(2025, 0, review, distanceEnabled = true).metrics.any { it.label == "Dystans roku" })
        assertFalse(yearShareCardContent(2025, 0, review, distanceEnabled = false).metrics.any { it.label == "Dystans roku" })
        assertTrue(monthShareCardContent(YearMonth.of(2025, 1), statistics, distanceEnabled = true).metrics.any { it.label == "Dystans" })
        assertFalse(monthShareCardContent(YearMonth.of(2025, 1), statistics, distanceEnabled = false).metrics.any { it.label == "Dystans" })
        assertFalse(
            monthShareCardContent(
                YearMonth.of(2025, 1),
                statistics.copy(totalKilometers = 0.0),
                distanceEnabled = true
            ).metrics.any { it.label == "Dystans" }
        )
    }

    private fun demoDuty() = Duty(
        id = 987654,
        date = LocalDate.of(2025, 1, 17),
        vehicleSeries = "ED160",
        vehicleNumber = "999",
        startTime = "05:15",
        endTime = "13:45",
        dutyDurationMinutes = 510,
        overtimeMinutes = 30,
        notes = "TAJNA_NOTATKA",
        legs = listOf(
            DutyLeg(
                startStation = "Warszawa Centralna",
                endStation = "Gdańsk Główny",
                trainNumber = "IC 900",
                vehicleSeries = "ED160",
                vehicleNumber = "999",
                distanceKm = 327.6
            )
        )
    )

    private fun saveScreenshotCopy(source: File, outputName: String) {
        val workingDirectory = File(System.getProperty("user.dir"))
        val appDirectory = if (workingDirectory.name == "app") workingDirectory else File(workingDirectory, "app")
        val outputFile = File(appDirectory, "build/outputs/roborazzi/share_cards/$outputName.png")
        outputFile.parentFile?.mkdirs()
        source.copyTo(outputFile, overwrite = true)
    }

    private data class ExportCase(
        val content: ShareCardContent,
        val format: ShareCardFormat,
        val density: Float,
        val fontScale: Float,
        val darkTheme: Boolean,
        val outputName: String
    )
}
