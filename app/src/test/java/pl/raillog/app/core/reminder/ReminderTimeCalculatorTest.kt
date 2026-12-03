package pl.raillog.app.core.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.raillog.app.domain.model.PlannedDuty
import pl.raillog.app.domain.model.PlannedKind
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ReminderTimeCalculatorTest {
    private val zone = ZoneId.of("Europe/Warsaw")
    private fun plan(date: LocalDate, start: String, end: String, id: Long = 1) = PlannedDuty(
        id, "uid$id", "135", PlannedKind.DUTY, date,
        Instant.parse(start).toEpochMilli(), Instant.parse(end).toEpochMilli()
    )

    @Test fun `shift crossing midnight reminds fifteen minutes after actual end`() {
        val duty = plan(LocalDate.of(2026, 12, 4), "2026-12-04T20:00:00Z", "2026-12-05T05:30:00Z")
        val result = ReminderTimeCalculator.next(Instant.parse("2026-12-05T05:00:00Z"), listOf(duty), emptySet(), true, false, LocalTime.of(21, 0), zone)
        assertEquals(Instant.parse("2026-12-05T05:45:00Z"), result?.at)
        assertNull(ReminderTimeCalculator.next(Instant.parse("2026-12-05T05:45:00Z"), emptyList(), emptySet(), true, false, LocalTime.of(21, 0), zone))
    }

    @Test fun `daily reminder uses next local hour`() {
        val now = Instant.parse("2026-12-03T19:30:00Z") // 20:30 in Warsaw
        val result = ReminderTimeCalculator.next(now, emptyList(), emptySet(), false, true, LocalTime.of(21, 0), zone)
        assertEquals(Instant.parse("2026-12-03T20:00:00Z"), result?.at)
    }

    @Test fun `earliest of plan and daily reminder wins`() {
        val duty = plan(LocalDate.of(2026, 12, 3), "2026-12-03T18:00:00Z", "2026-12-03T19:00:00Z")
        val now = Instant.parse("2026-12-03T19:10:00Z") // daily in 1h50, plan in 5m
        val result = ReminderTimeCalculator.next(now, listOf(duty), emptySet(), true, true, LocalTime.of(21, 0), zone)
        assertEquals(duty.id, result?.plannedDuty?.id)
        assertEquals(Instant.parse("2026-12-03T19:15:00Z"), result?.at)
    }
}
