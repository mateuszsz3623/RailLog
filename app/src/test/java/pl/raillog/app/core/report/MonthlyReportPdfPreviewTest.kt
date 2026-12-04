package pl.raillog.app.core.report

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import java.io.File
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MonthlyReportPdfPreviewTest {
    @Test
    fun rendersFictionalPolishMultiPagePreviewPngs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val month = YearMonth.of(2026, 12)
        val duties = (1..34).map { number ->
            Duty(
                id = number.toLong(),
                date = month.atDay((number - 1) % month.lengthOfMonth() + 1),
                dutyCode = (100 + number).toString(),
                startTime = if (number % 5 == 0) "22:15" else "06:00",
                endTime = if (number % 5 == 0) "05:45" else "14:00",
                overtimeMinutes = (number % 4) * 15,
                legs = listOf(
                    DutyLeg("Warszawa Wschodnia", "Łódź Fabryczna", "IC ${100 + number}", distanceKm = 60.5),
                    DutyLeg("Łódź Fabryczna", "Kraków Główny", "TLK ${200 + number}", distanceKm = 180.0),
                    DutyLeg("Kraków Główny", "Zakopane", "REGIO ${300 + number}", distanceKm = 105.0),
                    DutyLeg("Zakopane", "Gdynia Główna przez Bydgoszcz, Tczew i Malbork", "IC ${400 + number}", distanceKm = 650.0)
                )
            )
        }
        val report = MonthlyReportBuilder.build(month, duties, distanceEnabled = true)
        val pageCount = MonthlyReportPdf.previewPageCount(context, report)
        assertTrue("Expected multiple pages for preview fixture", pageCount > 1)
        (0 until pageCount).forEach { pageIndex ->
            val bitmap = MonthlyReportPdf.renderPreviewPage(context, report, "Żaneta Żółć", pageIndex)
            assertEquals(Bitmap.Config.ARGB_8888, bitmap.config)
            val output = File(System.getProperty("java.io.tmpdir"), "raillog-monthly-report-preview-page-${pageIndex + 1}.png")
            output.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            assertTrue(output.length() > 0)
            bitmap.recycle()
        }
    }
}
