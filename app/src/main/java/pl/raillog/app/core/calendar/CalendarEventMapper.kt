package pl.raillog.app.core.calendar

import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.PlannedDuty
import pl.raillog.app.core.util.DutyTimeCalculator
import java.time.LocalDateTime
import java.time.ZoneId

data class RailCalendarEvent(
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val description: String,
    val timeZone: String
)

object CalendarEventMapper {
    private val zone = ZoneId.of("Europe/Warsaw")

    fun fromDuty(duty: Duty): RailCalendarEvent {
        val route = duty.displayRoute.takeIf { it != "—" }
        val title = listOfNotNull(duty.displayDutyCode ?: "Służba", route).joinToString(" · ")
        val description = buildString {
            duty.legs.map { it.trainNumber.trim() }.filter { it.isNotEmpty() }.distinct()
                .takeIf { it.isNotEmpty() }?.let { append("Pociągi: ${it.joinToString(", ")}\n") }
            duty.allVehicles.takeIf { it.isNotEmpty() }?.let { append("Pojazdy: ${it.joinToString(", ")}\n") }
            append("#raillog\n#raillog-duty-${duty.id}")
        }
        val startMinutes = DutyTimeCalculator.parseTimeToMinutes(duty.startTime.orEmpty())
        val endMinutes = DutyTimeCalculator.parseTimeToMinutes(duty.endTime.orEmpty())
        if (startMinutes == null || endMinutes == null) {
            val date = duty.date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
            val next = duty.date.plusDays(1).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
            return RailCalendarEvent(title, date, next, true, description, "UTC")
        }
        val startDateTime = LocalDateTime.of(duty.date, java.time.LocalTime.of(startMinutes / 60, startMinutes % 60))
        var endDateTime = LocalDateTime.of(duty.date, java.time.LocalTime.of(endMinutes / 60, endMinutes % 60))
        if (endMinutes < startMinutes) endDateTime = endDateTime.plusDays(1)
        return RailCalendarEvent(title, startDateTime.atZone(zone).toInstant().toEpochMilli(),
            endDateTime.atZone(zone).toInstant().toEpochMilli(), false, description, zone.id)
    }

    fun fromPlan(duty: PlannedDuty): RailCalendarEvent = RailCalendarEvent(
        title = duty.displayName,
        startMillis = duty.startAt,
        endMillis = duty.endAt,
        allDay = false,
        description = "Plan służb\n#raillog\n#raillog-plan-${duty.id}",
        timeZone = zone.id
    )
}
