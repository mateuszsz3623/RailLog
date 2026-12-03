package pl.raillog.app.core.calendar

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class CalendarCleanupPolicyTest {
    private val fromDay = LocalDate.of(2026, 1, 1) // 60 dni przed 2 marca 2026
    private val railLog = "#raillog\n#raillog-duty-123"

    @Test
    fun removesOwnedEventsFromSixtyDayBoundaryAndAnyFutureDateOnly() {
        val boundaryAllDayUtc = fromDay.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val futureWarsawTime = LocalDateTime.of(2027, 4, 5, 23, 30).atZone(ZoneId.of("Europe/Warsaw")).toInstant().toEpochMilli()
        val oldDay = fromDay.minusDays(1).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()

        assertTrue(CalendarCleanupPolicy.shouldDeleteDuty(railLog, boundaryAllDayUtc, allDay = true, fromDay))
        assertTrue(CalendarCleanupPolicy.shouldDeleteDuty(railLog, futureWarsawTime, allDay = false, fromDay))
        assertFalse(CalendarCleanupPolicy.shouldDeleteDuty(railLog, oldDay, allDay = true, fromDay))
        assertFalse(CalendarCleanupPolicy.shouldDeleteDuty("spotkanie\n#raillog", futureWarsawTime, allDay = false, fromDay))
    }

    @Test
    fun routineCleanupOnlyRemovesMarkedDutiesNotPreviouslyExportedPlans() {
        val recent = LocalDate.of(2026, 1, 2).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val plan = "#raillog\n#raillog-plan-123"

        assertTrue(CalendarCleanupPolicy.shouldDeleteDuty(railLog, recent, allDay = true, fromDay))
        assertFalse(CalendarCleanupPolicy.shouldDeleteDuty(plan, recent, allDay = true, fromDay))
    }

    @Test
    fun usesWarsawDateForTimedEventsAndUtcDateForAllDayEvents() {
        val instantNearMidnight = LocalDateTime.of(2026, 1, 1, 0, 30)
            .atZone(ZoneId.of("Europe/Warsaw")).toInstant().toEpochMilli()

        assertTrue(CalendarCleanupPolicy.shouldDeleteDuty(railLog, instantNearMidnight, allDay = false, fromDay))
        assertFalse(CalendarCleanupPolicy.shouldDeleteDuty(railLog, instantNearMidnight, allDay = true, fromDay))
    }
}
