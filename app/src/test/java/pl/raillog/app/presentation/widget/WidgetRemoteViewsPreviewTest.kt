package pl.raillog.app.presentation.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetRemoteViewsPreviewTest {
    @OptIn(ExperimentalGlanceRemoteViewsApi::class)
    @Test
    fun rendersBothWidgetSizesWithTheSavedDecemberDutyAndDailyAmounts() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val zone = ZoneId.of("Europe/Warsaw")
        val duty = Duty(
            id = 1,
            date = LocalDate.of(2026, 12, 4),
            startTime = "06:00",
            endTime = "18:00",
            dutyDurationMinutes = 720,
            dutyCode = "126",
            legs = listOf(DutyLeg(startStation = "Poznań", endStation = "Warszawa", distanceKm = 500.0))
        )
        val state = WidgetStateBuilder.build(
            listOf(duty), emptyList(), Instant.parse("2026-12-04T08:00:00Z"), zone,
            distanceEnabled = true, amountsEnabled = true, rateGrosz = 90L
        )
        assertTrue(state.nextDutyLabel == "Służba 126")
        assertTrue(state.todayKilometersLabel == "500 km")
        assertTrue(state.todayAmountLabel == "450,00 zł")

        renderAndSave(context, state, DpSize(110.dp, 110.dp), compact = true, "compact")
        renderAndSave(context, state, DpSize(250.dp, 120.dp), compact = false, "wide")
    }

    @OptIn(ExperimentalGlanceRemoteViewsApi::class)
    private suspend fun renderAndSave(
        context: Context,
        state: RailLogWidgetState,
        size: DpSize,
        compact: Boolean,
        variant: String
    ) {
        val result = GlanceRemoteViews().compose(
            context = context,
            size = size,
            state = null,
        ) {
            GlanceTheme(colors = cabinColors) {
                WidgetContent(state, compact, Intent())
            }
        }
        val root = FrameLayout(context)
        val view = result.remoteViews.apply(context, root)
        val density = context.resources.displayMetrics.density
        val width = (size.width.value * density).toInt()
        val height = (size.height.value * density).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        val renderedText = collectText(view)
        assertTrue(renderedText.contains("Służba 126"))
        assertTrue(renderedText.contains("500 km"))
        assertTrue(renderedText.contains("450,00 zł"))
        assertTrue(renderedText.contains("+ Służba"))
        val workingDirectory = File(System.getProperty("user.dir"))
        val appDirectory = if (workingDirectory.name == "app") workingDirectory else File(workingDirectory, "app")
        val output = File(appDirectory, "build/outputs/roborazzi/widget_${variant}_2026-12-04.png")
        output.parentFile?.mkdirs()
        output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    private fun collectText(view: View): String = when (view) {
        is TextView -> view.text.toString()
        is ViewGroup -> (0 until view.childCount).joinToString(" ") { collectText(view.getChildAt(it)) }
        else -> ""
    }
}
