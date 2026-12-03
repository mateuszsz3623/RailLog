package pl.raillog.app.core.calendar

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class CalendarCleanupPolicyTest {
    private val fromDay = LocalDate.of(2026, 1, 1) // 60 dni przed 2 marca 2026
    private val railLog = "#raillog\n#raillog-plan-123"

    @Test
    fun removesOwnedEventsFromSixtyDayBoundaryAndAnyFutureDateOnly() {
        val boundaryAllDayUtc = fromDay.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val futureWarsawTime = LocalDateTime.of(2027, 4, 5, 23, 30).atZone(ZoneId.of("Europe/Warsaw")).toInstant().toEpochMilli()
        val oldDay = fromDay.minusDays(1).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()

        assertTrue(CalendarCleanupPolicy.shouldDelete(railLog, boundaryAllDayUtc, allDay = true, fromDay))
        assertTrue(CalendarCleanupPolicy.shouldDelete(railLog, futureWarsawTime, allDay = false, fromDay))
        assertFalse(CalendarCleanupPolicy.shouldDelete(railLog, oldDay, allDay = true, fromDay))
        assertFalse(CalendarCleanupPolicy.shouldDelete("spotkanie\n#raillog", futureWarsawTime, allDay = false, fromDay))
    }

    @Test
    fun usesWarsawDateForTimedEventsAndUtcDateForAllDayEvents() {
        val instantNearMidnight = LocalDateTime.of(2026, 1, 1, 0, 30)
            .atZone(ZoneId.of("Europe/Warsaw")).toInstant().toEpochMilli()

        assertTrue(CalendarCleanupPolicy.shouldDelete(railLog, instantNearMidnight, allDay = false, fromDay))
        assertFalse(CalendarCleanupPolicy.shouldDelete(railLog, instantNearMidnight, allDay = true, fromDay))
    }
}
