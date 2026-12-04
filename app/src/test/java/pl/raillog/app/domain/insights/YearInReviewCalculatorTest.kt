package pl.raillog.app.domain.insights

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

class YearInReviewCalculatorTest {
    @Test
    fun emptyYearReturnsEmptyAndNullableFacts() {
        val result = YearInReviewCalculator.calculate(emptyList(), 2025)

        assertEquals(0, result.dutyCount)
        assertNull(result.firstDuty)
        assertNull(result.kilometers)
    }

    @Test
    fun dutyDateOwnsOvernightServiceAcrossNewYear() {
        val overnightDuty = duty(
            date = LocalDate.of(2025, 12, 31),
            startTime = "23:00",
            endTime = "01:00",
            dutyDurationMinutes = 120
        )

        val result2025 = YearInReviewCalculator.calculate(listOf(overnightDuty), 2025)
        val result2026 = YearInReviewCalculator.calculate(listOf(overnightDuty), 2026)

        assertEquals(1, result2025.dutyCount)
        assertEquals(1, result2025.nightCount)
        assertEquals(LocalDate.of(2025, 12, 31), result2025.firstDuty)
        assertEquals(0, result2026.dutyCount)
        assertEquals(0, result2026.nightCount)
    }

    @Test
    fun nightWindowIncludesEarlyHoursButNotBoundaryTouchOrZeroDuration() {
        val duties = listOf(
            duty(LocalDate.of(2025, 1, 1), "05:00", "06:00"),
            duty(LocalDate.of(2025, 1, 2), "21:00", "22:00"),
            duty(LocalDate.of(2025, 1, 3), "06:00", "07:00"),
            duty(LocalDate.of(2025, 1, 4), "02:00", "02:00"),
            duty(LocalDate.of(2025, 1, 5), "23:00", "06:00")
        )

        val result = YearInReviewCalculator.calculate(duties, 2025)

        assertEquals(2, result.nightCount)
    }

    @Test
    fun unknownDurationDoesNotBecomeBusiestMonth() {
        val duty = duty(date = LocalDate.of(2025, 5, 1))

        val result = YearInReviewCalculator.calculate(listOf(duty), 2025)

        assertNull(result.busiestMonth)
        assertNull(result.longestDutyMinutes)
    }

    @Test
    fun incompleteLegsDoNotCreateRankedRoute() {
        val incompleteRoute = duty(
            date = LocalDate.of(2025, 5, 1),
            legs = listOf(
                DutyLeg(startStation = "A"),
                DutyLeg(endStation = "B")
            )
        )

        val result = YearInReviewCalculator.calculate(listOf(incompleteRoute), 2025)

        assertNull(result.mostFrequentRoute)
    }

    @Test
    fun calculatesDistanceLongestLegDailyStreakAndDeterministicTies() {
        val duties = listOf(
            duty(
                date = LocalDate.of(2025, 2, 1),
                startTime = "08:00",
                endTime = "10:00",
                vehicleSeries = "ET22",
                legs = listOf(DutyLeg("B", "C", distanceKm = 50.0))
            ),
            duty(
                date = LocalDate.of(2025, 1, 31),
                startTime = "08:00",
                endTime = "10:00",
                vehicleSeries = "ED160",
                legs = listOf(DutyLeg("A", "B", distanceKm = 100.0))
            ),
            duty(
                date = LocalDate.of(2025, 1, 31),
                startTime = "12:00",
                endTime = "14:00",
                vehicleSeries = "ET22",
                legs = listOf(DutyLeg("D", "E", distanceKm = 20.0))
            ),
            duty(
                date = LocalDate.of(2025, 2, 2),
                startTime = "12:00",
                endTime = "14:00",
                vehicleSeries = "ED160",
                legs = listOf(DutyLeg("E", "F", distanceKm = 20.0))
            )
        )

        val result = YearInReviewCalculator.calculate(duties, 2025)

        assertEquals(4, result.dutyCount)
        assertEquals(3, result.longestDutyDayStreak)
        assertEquals(190.0, result.kilometers!!, 0.0001)
        assertEquals(LongestLeg("A", "B", 100.0), result.longestLeg)
        assertEquals("ED160", result.mostFrequentSeries)
        assertEquals("A → B", result.mostFrequentRoute)
        assertEquals(YearMonth.of(2025, 1), result.busiestMonth)
        assertEquals(LocalTime.of(8, 0), result.earliestStart)
        assertTrue(result.uniqueStationCount > 0)
    }

    @Test
    fun usesStoredDurationAsFallbackWhenTimesAreUnavailable() {
        val storedDurationDuty = duty(
            date = LocalDate.of(2025, 5, 1),
            dutyDurationMinutes = 90
        )

        val result = YearInReviewCalculator.calculate(listOf(storedDurationDuty), 2025)

        assertEquals(90, result.workedMinutes)
        assertEquals(90, result.longestDutyMinutes)
        assertNull(result.earliestStart)
        assertNull(result.kilometers)
    }

    @Test
    fun missingOrUnknownSeriesDoesNotCountAsVehicleOrSeries() {
        val unknownVehicle = duty(
            date = LocalDate.of(2025, 5, 1),
            vehicleNumber = "007",
            legs = listOf(DutyLeg(vehicleSeries = "—", vehicleNumber = "008"))
        )

        val result = YearInReviewCalculator.calculate(listOf(unknownVehicle), 2025)

        assertEquals(0, result.uniqueVehicleCount)
        assertNull(result.mostFrequentSeries)
    }

    private fun duty(
        date: LocalDate,
        startTime: String? = null,
        endTime: String? = null,
        dutyDurationMinutes: Int = 0,
        vehicleSeries: String? = null,
        vehicleNumber: String? = null,
        legs: List<DutyLeg> = emptyList()
    ) = Duty(
        date = date,
        startTime = startTime,
        endTime = endTime,
        dutyDurationMinutes = dutyDurationMinutes,
        vehicleSeries = vehicleSeries,
        vehicleNumber = vehicleNumber,
        legs = legs
    )
}
