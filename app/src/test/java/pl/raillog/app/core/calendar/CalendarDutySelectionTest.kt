package pl.raillog.app.core.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.raillog.app.domain.model.Duty
import java.time.LocalDate

class CalendarDutySelectionTest {
    @Test
    fun filtersInclusiveRangeBeyondSixtyDaysAndTracksSelectionCount() {
        val start = LocalDate.of(2025, 1, 1)
        val duties = listOf(
            Duty(id = 1, date = start.minusDays(1)),
            Duty(id = 2, date = start),
            Duty(id = 3, date = start.plusDays(90)),
            Duty(id = 4, date = start.plusDays(91))
        )

        val results = CalendarDutySelection.inRange(duties, start, start.plusDays(90))
        val selected = CalendarDutySelection.selected(results, setOf(2, 3))

        assertEquals(listOf(2L, 3L), results.map { it.id })
        assertEquals(2, selected.size)
    }

    @Test
    fun emptyRangeHasNoResultsOrSelectableDuties() {
        val results = CalendarDutySelection.inRange(
            listOf(Duty(id = 1, date = LocalDate.of(2025, 1, 1))),
            LocalDate.of(2025, 2, 1),
            LocalDate.of(2025, 3, 1)
        )

        assertTrue(results.isEmpty())
        assertTrue(CalendarDutySelection.selected(results, setOf(1)).isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsReversedDateRange() {
        CalendarDutySelection.inRange(emptyList(), LocalDate.of(2025, 2, 1), LocalDate.of(2025, 1, 1))
    }
}
