package pl.raillog.app.core.calendar

import pl.raillog.app.domain.model.Duty
import pl.raillog.app.core.util.DutyTimeCalculator
import java.time.LocalDateTime
import java.time.ZoneId

data class RailCalendarEvent(
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val description: String,
    val timeZone: String,
    val uid2445: String
)

object CalendarEventMapper {
    private val zone = ZoneId.of("Europe/Warsaw")

    fun fromDuty(duty: Duty): RailCalendarEvent {
        val route = duty.displayRouteWithPassengers.takeIf { it != "—" }
        val title = listOfNotNull(duty.displayDutyCode ?: "Służba", route).joinToString(" · ")
        val description = buildList {
            duty.legs.filterNot { it.isPassenger }.map { it.trainNumber.trim() }.filter { it.isNotEmpty() }.distinct()
                .takeIf { it.isNotEmpty() }?.let { add("Pociągi: ${it.joinToString(", ")}") }
            duty.allVehicles.takeIf { it.isNotEmpty() }?.let { add("Pojazdy: ${it.joinToString(", ")}") }
        }.joinToString("\n")
        val uid2445 = CalendarCleanupPolicy.uidForDuty(duty.id)
        val startMinutes = DutyTimeCalculator.parseTimeToMinutes(duty.startTime.orEmpty())
        val endMinutes = DutyTimeCalculator.parseTimeToMinutes(duty.endTime.orEmpty())
        if (startMinutes == null || endMinutes == null) {
            val date = duty.date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
            val next = duty.date.plusDays(1).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
            return RailCalendarEvent(title, date, next, true, description, "UTC", uid2445)
        }
        val startDateTime = LocalDateTime.of(duty.date, java.time.LocalTime.of(startMinutes / 60, startMinutes % 60))
        var endDateTime = LocalDateTime.of(duty.date, java.time.LocalTime.of(endMinutes / 60, endMinutes % 60))
        if (endMinutes < startMinutes) endDateTime = endDateTime.plusDays(1)
        return RailCalendarEvent(title, startDateTime.atZone(zone).toInstant().toEpochMilli(),
            endDateTime.atZone(zone).toInstant().toEpochMilli(), false, description, zone.id, uid2445)
    }
}
