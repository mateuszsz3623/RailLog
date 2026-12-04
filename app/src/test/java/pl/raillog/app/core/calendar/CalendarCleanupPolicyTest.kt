package pl.raillog.app.core.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarCleanupPolicyTest {
    @Test
    fun recognizesExactRailLogSourceAndDutyId() {
        assertTrue(CalendarCleanupPolicy.hasRailLogSource("#raillog\n#raillog-duty-123"))
        assertEquals(123L, CalendarCleanupPolicy.dutySourceId("#raillog\n#raillog-duty-123"))
        assertEquals(123L, CalendarCleanupPolicy.dutySourceId("opis\n#raillog\n#raillog-duty-123"))
    }

    @Test
    fun rejectsMissingAmbiguousAndMalformedSourceTags() {
        assertFalse(CalendarCleanupPolicy.hasRailLogSource("spotkanie\n#raillog-duty-123"))
        assertFalse(CalendarCleanupPolicy.hasRailLogSource("#raillog\n#raillog-duty-123\n#raillog-plan-4"))
        assertEquals(null, CalendarCleanupPolicy.dutySourceId("#raillog\n#raillog-plan-4"))
        assertEquals(null, CalendarCleanupPolicy.dutySourceId("#raillog\n#raillog-duty-x"))
    }

    @Test
    fun recognizesOnlyStrictRailLogDutyUids() {
        val uid = CalendarCleanupPolicy.uidForDuty(321)
        assertEquals(321L, CalendarCleanupPolicy.dutyIdFromUid(uid))
        assertTrue(CalendarCleanupPolicy.hasRailLogSource("", uid))
        assertEquals(321L, CalendarCleanupPolicy.dutySourceId("#raillog\n#raillog-duty-123", uid))
        assertFalse(CalendarCleanupPolicy.hasRailLogSource("", "raillog-duty-321@evil.example"))
        assertFalse(CalendarCleanupPolicy.hasRailLogUid("RAILLOG-duty-321@pl.raillog.app"))
        assertEquals(null, CalendarCleanupPolicy.dutyIdFromUid("raillog-duty-x@pl.raillog.app"))
    }
}
