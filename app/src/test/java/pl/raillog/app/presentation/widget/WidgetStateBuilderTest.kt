package pl.raillog.app.presentation.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.raillog.app.core.util.WorkingTimeNorm
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import pl.raillog.app.domain.model.PlannedDuty
import pl.raillog.app.domain.model.PlannedKind
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.YearMonth

class WidgetStateBuilderTest {
    private val zone = ZoneId.of("Europe/Warsaw")
    private val now = Instant.parse("2026-12-04T08:00:00Z")
    private val today = LocalDate.of(2026, 12, 4)

    @Test fun savedDutyWinsOverEndedTodaysPlanAndShowsTheExpected126KmAndFare() {
        val saved = duty(id = 1, code = "126", legs = listOf(DutyLeg("A", "B", distanceKm = 500.0)))
        val endedPlan = planned(id = 1, date = today, code = "999", start = "06:00", end = "07:00")

        val state = WidgetStateBuilder.build(
            listOf(saved), listOf(endedPlan), now, zone,
            distanceEnabled = true, amountsEnabled = true, rateGrosz = 90L
        )

        assertEquals("Służba 126", state.nextDutyLabel)
        assertNull(state.nextDutyTime)
        assertEquals("500 km", state.todayKilometersLabel)
        assertEquals("450,00 zł", state.todayAmountLabel)
        assertEquals(WorkingTimeNorm.normHours(YearMonth.of(2026, 12)) * 60, state.normMinutes)
    }

    @Test fun sumsEverySavedDutyAndLabelsMultipleEntriesDeterministically() {
        val first = duty(id = 2, code = "126", legs = listOf(DutyLeg(distanceKm = 200.0)))
        val second = duty(id = 1, code = "127", legs = listOf(DutyLeg(distanceKm = 300.0)))
        val state = WidgetStateBuilder.build(
            listOf(first, second), emptyList(), now, zone,
            distanceEnabled = true, amountsEnabled = true, rateGrosz = 90L
        )
        assertEquals("Służba 127 · +1", state.nextDutyLabel)
        assertEquals("500 km", state.todayKilometersLabel)
        assertEquals("450,00 zł", state.todayAmountLabel)
    }

    @Test fun savedDutyWithoutNumberUsesSimpleFallback() {
        val state = WidgetStateBuilder.build(listOf(duty(id = 1, code = null)), emptyList(), now, zone)
        assertEquals("Służba zapisana", state.nextDutyLabel)
        assertNull(state.todayKilometersLabel)
        assertNull(state.todayAmountLabel)
    }

    @Test fun plannedDutyRemainsVisibleAfterEndAndNumberIsReducedToItsIdentifier() {
        val state = WidgetStateBuilder.build(
            emptyList(), listOf(planned(id = 1, date = today, code = "126 Warszawa", start = "06:00", end = "07:00")), now, zone
        )
        assertEquals("Służba 126", state.nextDutyLabel)
        assertEquals("06:00–07:00", state.nextDutyTime)
    }

    @Test fun futureDutyShowsDateAndNonNumericCodeFallsBackToGenericPlanLabel() {
        val future = today.plusDays(2)
        val state = WidgetStateBuilder.build(
            emptyList(), listOf(planned(id = 1, date = future, code = "Warszawa", start = "06:00", end = "14:00")), now, zone
        )
        assertEquals("Służba z planu", state.nextDutyLabel)
        assertEquals("6.12 · 06:00–14:00", state.nextDutyTime)
    }

    @Test fun overnightPlanIsShownButCompletedPastPlanIsNeverSelected() {
        val yesterday = today.minusDays(1)
        val completed = planned(id = 1, date = yesterday, code = "126", start = "02:00", end = "04:00")
        val overnight = planned(id = 2, date = yesterday, code = "127", start = "22:00", end = "10:00")
        val state = WidgetStateBuilder.build(emptyList(), listOf(completed, overnight), now, zone)
        assertEquals("Służba 127", state.nextDutyLabel)
        assertEquals("3.12 · 22:00–10:00", state.nextDutyTime)
        val pastOnly = WidgetStateBuilder.build(emptyList(), listOf(completed), now, zone)
        assertEquals("Dziś wolne", pastOnly.nextDutyLabel)
    }

    @Test fun reserveAndNoPlanHaveClearLabels() {
        val reserve = planned(id = 1, date = today, code = "Rezerwa · EU-200", start = "08:00", end = "16:00", kind = PlannedKind.RESERVE)
        assertEquals("Rezerwa", WidgetStateBuilder.build(emptyList(), listOf(reserve), now, zone).nextDutyLabel)
        assertEquals("Dziś wolne", WidgetStateBuilder.build(emptyList(), emptyList(), now, zone).nextDutyLabel)
    }

    @Test fun pasMissingKmDisabledSettingsAndZeroFareAreHandled() {
        val duty = duty(id = 1, code = "126", legs = listOf(
            DutyLeg(distanceKm = 10.0),
            DutyLeg(distanceKm = 900.0, isPassenger = true),
            DutyLeg(distanceKm = null)
        ))
        val off = WidgetStateBuilder.build(listOf(duty), emptyList(), now, zone)
        assertNull(off.todayKilometersLabel)
        assertNull(off.todayAmountLabel)
        val distanceOnly = WidgetStateBuilder.build(listOf(duty), emptyList(), now, zone, distanceEnabled = true)
        assertEquals("10 km", distanceOnly.todayKilometersLabel)
        assertNull(distanceOnly.todayAmountLabel)
        val zeroFare = WidgetStateBuilder.build(
            listOf(duty.copy(legs = listOf(DutyLeg(distanceKm = 0.1)))), emptyList(), now, zone,
            distanceEnabled = true, amountsEnabled = true, rateGrosz = 1L
        )
        assertEquals("0,1 km", zeroFare.todayKilometersLabel)
        assertEquals("0,00 zł", zeroFare.todayAmountLabel)
    }

    @Test fun customNormAndRateAreUsedForDaySummary() {
        val duty = duty(id = 1, code = "126", legs = listOf(DutyLeg(distanceKm = 500.0)))
        val at45 = WidgetStateBuilder.build(listOf(duty), emptyList(), now, zone, customNormMinutes = 9_150,
            distanceEnabled = true, amountsEnabled = true, rateGrosz = 45L)
        val at90 = WidgetStateBuilder.build(listOf(duty), emptyList(), now, zone, customNormMinutes = 9_150,
            distanceEnabled = true, amountsEnabled = true, rateGrosz = 90L)
        assertEquals(9_150, at90.normMinutes)
        assertEquals("225,00 zł", at45.todayAmountLabel)
        assertEquals("450,00 zł", at90.todayAmountLabel)
    }

    private fun duty(id: Long, code: String?, legs: List<DutyLeg> = emptyList()) = Duty(
        id = id, date = today, dutyCode = code, startTime = "06:00", endTime = "18:00",
        dutyDurationMinutes = 720, legs = legs
    )

    private fun planned(
        id: Long,
        date: LocalDate,
        code: String,
        start: String,
        end: String,
        kind: PlannedKind = PlannedKind.DUTY
    ) = PlannedDuty(
        id = id, uid = "id$id", code = code, kind = kind, date = date,
        startAt = date.atTime(java.time.LocalTime.parse(start)).atZone(zone).toInstant().toEpochMilli(),
        endAt = if (end < start) date.plusDays(1).atTime(java.time.LocalTime.parse(end)).atZone(zone).toInstant().toEpochMilli()
            else date.atTime(java.time.LocalTime.parse(end)).atZone(zone).toInstant().toEpochMilli()
    )
}
