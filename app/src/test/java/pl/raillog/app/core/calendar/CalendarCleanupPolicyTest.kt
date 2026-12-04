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
}
