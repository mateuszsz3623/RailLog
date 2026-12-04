package pl.raillog.app.core.calendar

import pl.raillog.app.domain.model.Duty
import java.time.LocalDate

object CalendarDutySelection {
    fun inRange(duties: List<Duty>, from: LocalDate, to: LocalDate): List<Duty> {
        require(from <= to) { "Data początkowa nie może być późniejsza niż końcowa." }
        return duties.filter { it.date in from..to }.sortedBy { it.date }
    }

    fun selected(duties: List<Duty>, selectedIds: Set<Long>): List<Duty> =
        duties.filter { it.id in selectedIds }
}
