package pl.raillog.app.core.calendar

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object CalendarCleanupPolicy {
    private val sourceTag = Regex("#raillog-(?:plan|duty)-\\d+")
    private val timedZone = ZoneId.of("Europe/Warsaw")

    fun hasRailLogSource(description: String): Boolean {
        val lines = description.lineSequence().map(String::trim).toList()
        return lines.contains("#raillog") && lines.count(sourceTag::matches) == 1
    }

    fun shouldDelete(description: String, startMillis: Long, allDay: Boolean, fromDay: LocalDate): Boolean {
        if (!hasRailLogSource(description)) return false
        val zone = if (allDay) ZoneId.of("UTC") else timedZone
        return Instant.ofEpochMilli(startMillis).atZone(zone).toLocalDate() >= fromDay
    }
}
