package pl.raillog.app.core.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test
import pl.raillog.app.core.util.WorkingTimeNorm
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import java.time.LocalDate
import java.time.YearMonth
import java.math.BigInteger

class MonthlyReportBuilderTest {
    private val month = YearMonth.of(2026, 12)

    @Test
    fun filtersMonthAndSumsHoursOvertimeKilometersAndNorm() {
        val duties = listOf(
            Duty(id = 1, date = LocalDate.of(2026, 12, 3), dutyCode = "135", startTime = "22:00", endTime = "06:00",
                overtimeMinutes = 45, legs = listOf(DutyLeg("Warszawa Wsch.", "Kraków Gł.", "IC 123", distanceKm = 310.5))),
            Duty(id = 2, date = LocalDate.of(2026, 12, 8), startTime = "06:00", endTime = "14:30", dutyDurationMinutes = 0,
                overtimeMinutes = 15, legs = listOf(DutyLeg("Kraków Gł.", "Gdynia Główna", "TLK 456", distanceKm = 20.0))),
            Duty(id = 3, date = LocalDate.of(2027, 1, 1), startTime = "08:00", endTime = "16:00")
        )

        val report = MonthlyReportBuilder.build(month, duties, distanceEnabled = true)
        assertEquals(2, report.totals.dutyCount)
        assertEquals(990, report.totals.workedMinutes)
        assertEquals(60, report.totals.overtimeMinutes)
        assertEquals(330.5, report.totals.kilometers, 0.001)
        assertEquals(WorkingTimeNorm.normHours(month) * 60, report.totals.normMinutes)
        assertEquals("22:00", report.rows.first().startTime)
        assertEquals("06:00", report.rows.first().endTime)
        assertEquals(480, report.rows.first().workedMinutes)
    }

    @Test
    fun distanceCanBeOmittedAndLongMonthSplitsIntoPages() {
        val duties = (1..25).map { dayIndex ->
            Duty(id = dayIndex.toLong(), date = month.atDay((dayIndex - 1) % month.lengthOfMonth() + 1),
                startTime = "08:00", endTime = "16:00", legs = listOf(DutyLeg(distanceKm = 12.0)))
        }
        val report = MonthlyReportBuilder.build(month, duties, distanceEnabled = false)

        assertNull(report.rows.first().kilometers)
        assertEquals(0.0, report.totals.kilometers, 0.0)
        assertEquals(3, report.pages.size)
        assertEquals(12, report.pages.first().size)
        assertEquals(1, report.pages.last().size)
        assertTrue(report.pages.all { it.size <= MonthlyReportBuilder.ROWS_PER_PAGE })
    }

    @Test
    fun reportAddsSeriesAndFareOnlyWhenBothSettingsAndCountedKilometersExist() {
        val duties = listOf(
            Duty(id = 1, date = month.atDay(2), vehicleSeries = "EU07", legs = listOf(
                DutyLeg(vehicleSeries = "EU07", distanceKm = 100.0),
                DutyLeg(vehicleSeries = "ET22", distanceKm = 50.0),
                DutyLeg(vehicleSeries = "EN57", distanceKm = 900.0, isPassenger = true)
            )),
            Duty(id = 2, date = month.atDay(3), vehicleSeries = "EP07", legs = listOf(DutyLeg(distanceKm = null))),
            Duty(id = 3, date = month.atDay(4), vehicleSeries = "ED160", legs = listOf(DutyLeg(distanceKm = 200.0)))
        )

        val priced = MonthlyReportBuilder.build(month, duties, distanceEnabled = true, amountsEnabled = true, rateGrosz = 45L)
        assertEquals("EU07 • ET22", priced.rows[0].vehicleSeries)
        assertEquals("EP07", priced.rows[1].vehicleSeries)
        assertEquals(BigInteger.valueOf(6750), priced.rows[0].amountGrosze)
        assertNull(priced.rows[1].amountGrosze)
        assertEquals(BigInteger.valueOf(15750), priced.totals.amountGrosze)
        assertTrue(priced.includesAmounts)

        val hidden = MonthlyReportBuilder.build(month, duties, distanceEnabled = true, amountsEnabled = false, rateGrosz = 45L)
        assertEquals(150.0, hidden.rows[0].kilometers!!, 0.0)
        assertNull(hidden.rows[0].amountGrosze)
        assertFalse(hidden.includesAmounts)

        val parentOff = MonthlyReportBuilder.build(month, duties, distanceEnabled = false, amountsEnabled = true, rateGrosz = 45L)
        assertNull(parentOff.rows[0].kilometers)
        assertNull(parentOff.rows[0].amountGrosze)
        assertFalse(parentOff.includesAmounts)
    }

    @Test
    fun amountsAndRateAreOmittedWhenMonthHasOnlyMissingOrPassengerKilometers() {
        val duties = listOf(
            Duty(date = month.atDay(2), vehicleSeries = "EP07", legs = listOf(DutyLeg(distanceKm = null))),
            Duty(date = month.atDay(3), legs = listOf(DutyLeg(distanceKm = 200.0, isPassenger = true)))
        )
        val report = MonthlyReportBuilder.build(month, duties, distanceEnabled = true, amountsEnabled = true, rateGrosz = 45L)
        assertFalse(report.includesAmounts)
        assertNull(report.totals.amountGrosze)
        assertTrue(report.rows.all { it.amountGrosze == null })
        assertNull(report.rows[1].kilometers)
    }

    @Test
    fun customNormMinutesAreStoredForTheReportedMonth() {
        val report = MonthlyReportBuilder.build(month, emptyList(), distanceEnabled = false, normMinutes = 9_150)
        assertEquals(9_150, report.totals.normMinutes)
        assertEquals("152 h 30 min", MonthlyReportBuilder.formatNorm(report.totals.normMinutes))
        val automatic = MonthlyReportBuilder.build(month, emptyList(), distanceEnabled = false)
        assertEquals(WorkingTimeNorm.normHours(month) * 60, automatic.totals.normMinutes)
    }
}
