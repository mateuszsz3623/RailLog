package pl.raillog.app.presentation.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import pl.raillog.app.core.util.WorkingTimeNorm
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.PlannedDuty
import pl.raillog.app.domain.model.PlannedKind
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.YearMonth

class WidgetStateBuilderTest {
    private val zone = ZoneId.of("Europe/Warsaw")
    private val now = Instant.parse("2026-06-15T08:00:00Z")

    @Test fun buildsNextDutyAndMonthHoursFromOneClockAndZone() {
        val duties = listOf(
            Duty(date = LocalDate.of(2026, 6, 2), startTime = "08:00", endTime = "16:30", dutyDurationMinutes = 1),
            Duty(date = LocalDate.of(2026, 5, 28), dutyDurationMinutes = 600)
        )
        val planned = listOf(
            planned(id = 1, date = LocalDate.of(2026, 6, 16), start = "10:00", end = "18:00"),
            planned(id = 2, date = LocalDate.of(2026, 6, 15), start = "07:00", end = "09:00")
        )

        val state = WidgetStateBuilder.build(duties, planned, now, zone)

        assertEquals("Służba 135", state.nextDutyLabel)
        assertEquals("16.06 · 10:00–18:00", state.nextDutyTime)
        assertEquals(510, state.workedMinutes)
        assertEquals(WorkingTimeNorm.normHours(YearMonth.of(2026, 6)), state.normHours)
        assertEquals("15.06", state.compactDateLabel)
    }

    @Test fun returnsFreeWhenNoPlannedDutyIsUpcomingAndUsesStoredDurationFallback() {
        val duties = listOf(Duty(date = LocalDate.of(2026, 6, 1), dutyDurationMinutes = 125))
        val past = planned(id = 3, date = LocalDate.of(2026, 6, 15), start = "06:00", end = "07:00")

        val state = WidgetStateBuilder.build(duties, listOf(past), now, zone)

        assertEquals("Dziś wolne", state.nextDutyLabel)
        assertNull(state.nextDutyTime)
        assertEquals(125, state.workedMinutes)
    }

    private fun planned(id: Long, date: LocalDate, start: String, end: String) = PlannedDuty(
        id = id, uid = "id$id", code = "135", kind = PlannedKind.DUTY, date = date,
        startAt = date.atTime(java.time.LocalTime.parse(start)).atZone(zone).toInstant().toEpochMilli(),
        endAt = date.atTime(java.time.LocalTime.parse(end)).atZone(zone).toInstant().toEpochMilli()
    )
}
