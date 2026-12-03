package pl.raillog.app.core.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import java.time.LocalDate

class CalendarEventMapperTest {
    @Test
    fun mapsOvernightDutyAndFullRouteWithRailLogSourceMarker() {
        val duty = Duty(id = 42, date = LocalDate.of(2026, 12, 3), dutyCode = "135", startTime = "22:00", endTime = "06:00",
            legs = listOf(DutyLeg("Warszawa Wsch.", "Łódź", "IC 123"), DutyLeg("Łódź", "Kraków Gł.", "IC 456")))
        val event = CalendarEventMapper.fromDuty(duty)

        assertEquals("Służba 135 · Warszawa Wsch. → Łódź → Kraków Gł.", event.title)
        assertEquals(8 * 60 * 60_000L, event.endMillis - event.startMillis)
        assertEquals("Europe/Warsaw", event.timeZone)
        assertTrue(event.description.contains("#raillog\n#raillog-duty-42"))
        assertTrue(event.description.contains("Pociągi: IC 123, IC 456"))
    }

    @Test
    fun missingHoursMapToUtcAllDayEvent() {
        val event = CalendarEventMapper.fromDuty(Duty(id = 7, date = LocalDate.of(2026, 12, 3)))
        assertTrue(event.allDay)
        assertEquals("UTC", event.timeZone)
        assertEquals(24 * 60 * 60_000L, event.endMillis - event.startMillis)
        assertTrue(event.description.contains("#raillog-duty-7"))
    }

    @Test
    fun equalTimesDoNotBecomeTwentyFourHourDuty() {
        val event = CalendarEventMapper.fromDuty(Duty(id = 8, date = LocalDate.of(2026, 12, 3), startTime = "08:00", endTime = "08:00"))
        assertFalse(event.allDay)
        assertEquals(event.startMillis, event.endMillis)
    }
}
