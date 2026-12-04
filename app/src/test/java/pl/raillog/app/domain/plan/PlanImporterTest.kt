package pl.raillog.app.domain.plan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PlanImporterTest {
    @Test
    fun parsesIcsThroughExistingImporter() {
        val events = PlanImporter.parse("""BEGIN:VCALENDAR
VERSION:2.0
BEGIN:VEVENT
UID:shift-1
DTSTART;TZID=Europe/Warsaw:20261202T060000
DTEND;TZID=Europe/Warsaw:20261202T140000
SUMMARY:Służba 135
END:VEVENT
END:VCALENDAR""")

        assertEquals(1, events.size)
        assertEquals("shift-1", events.single().uid)
        assertEquals("Służba 135", events.single().summary)
    }

    @Test
    fun rejectsNonCalendarText() {
        assertThrows(InvalidPlanCalendarException::class.java) { PlanImporter.parse("strona błędu") }
    }
}
