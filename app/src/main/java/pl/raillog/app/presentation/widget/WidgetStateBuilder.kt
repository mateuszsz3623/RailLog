package pl.raillog.app.presentation.widget

import pl.raillog.app.core.util.WorkingTimeNorm
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.PlannedDuty
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class RailLogWidgetState(
    val dateLabel: String,
    val compactDateLabel: String,
    val nextDutyLabel: String,
    val nextDutyTime: String?,
    val compactNextDutyLabel: String,
    val compactNextDutyTime: String?,
    val workedMinutes: Int,
    val normHours: Int
)

object WidgetStateBuilder {
    private val dateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("pl"))

    fun build(
        duties: List<Duty>,
        plannedDuties: List<PlannedDuty>,
        now: Instant,
        zone: ZoneId
    ): RailLogWidgetState {
        val today = now.atZone(zone).toLocalDate()
        val month = YearMonth.from(today)
        val savedDates = duties.mapTo(mutableSetOf()) { it.date }
        val next = plannedDuties
            .asSequence()
            .filter { it.endAt > now.toEpochMilli() && it.date !in savedDates }
            .minByOrNull { it.startAt }
        val minutes = duties.asSequence()
            .filter { YearMonth.from(it.date) == month }
            .sumOf { it.calculatedDurationMinutes ?: it.dutyDurationMinutes.takeIf { value -> value > 0 } ?: 0 }
        return RailLogWidgetState(
            dateLabel = today.format(dateFormatter).replaceFirstChar { it.uppercase() },
            compactDateLabel = today.format(DateTimeFormatter.ofPattern("d.MM")),
            nextDutyLabel = next?.displayName ?: "Dziś wolne",
            nextDutyTime = next?.let { "${it.date.format(DateTimeFormatter.ofPattern("d.MM"))} · ${it.timeRange(zone)}" },
            compactNextDutyLabel = next?.displayName?.take(13)?.let { if (next.displayName.length > 13) "$it…" else it } ?: "Dziś wolne",
            compactNextDutyTime = next?.let { "${it.date.format(DateTimeFormatter.ofPattern("d.MM"))} ${it.startTime(zone)}–${it.endTime(zone)}" },
            workedMinutes = minutes,
            normHours = WorkingTimeNorm.normHours(month)
        )
    }
}
