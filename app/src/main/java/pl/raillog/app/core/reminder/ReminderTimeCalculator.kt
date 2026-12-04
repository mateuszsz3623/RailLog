package pl.raillog.app.core.reminder

import pl.raillog.app.domain.model.PlannedDuty
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Pure reminder date calculation; timestamps are absolute instants and daily time uses the supplied zone. */
object ReminderTimeCalculator {
    data class Occurrence(val at: Instant, val plannedDuty: PlannedDuty? = null)

    fun next(
        now: Instant,
        plannedDuties: List<PlannedDuty>,
        savedDutyDates: Set<LocalDate>,
        afterDutyEnabled: Boolean,
        dailyEnabled: Boolean,
        dailyTime: LocalTime,
        zone: ZoneId
    ): Occurrence? {
        val plan = if (afterDutyEnabled) plannedDuties.asSequence()
            .distinctBy { it.id }
            .filter { it.date !in savedDutyDates }
            .map { Occurrence(Instant.ofEpochMilli(it.endAt).plusSeconds(15 * 60L), it) }
            .filter { it.at.isAfter(now) }
            .minByOrNull { it.at } else null
        val daily = if (dailyEnabled) {
            var candidate = now.atZone(zone).toLocalDate().atTime(dailyTime).atZone(zone).toInstant()
            if (!candidate.isAfter(now)) candidate = candidate.atZone(zone).toLocalDate().plusDays(1).atTime(dailyTime).atZone(zone).toInstant()
            Occurrence(candidate)
        } else null
        return listOfNotNull(plan, daily).minByOrNull { it.at }
    }
}
