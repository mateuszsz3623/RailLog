package pl.raillog.app.presentation.widget

import pl.raillog.app.core.util.WorkingTimeNorm
import pl.raillog.app.domain.distance.KilometerAmounts
import pl.raillog.app.domain.distance.KmFormat
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.PlannedDuty
import pl.raillog.app.domain.model.PlannedKind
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
    val normMinutes: Int,
    val todayKilometersLabel: String?,
    val todayAmountLabel: String?
)

object WidgetStateBuilder {
    private val dateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("pl"))
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d.MM")

    fun build(
        duties: List<Duty>,
        plannedDuties: List<PlannedDuty>,
        now: Instant,
        zone: ZoneId,
        customNormMinutes: Int? = null,
        distanceEnabled: Boolean = false,
        amountsEnabled: Boolean = false,
        rateGrosz: Long = 45L
    ): RailLogWidgetState {
        val today = now.atZone(zone).toLocalDate()
        val month = YearMonth.from(today)
        val todayDuties = duties.filter { it.date == today }.sortedBy { it.id }
        val savedDates = duties.mapTo(mutableSetOf()) { it.date }
        val todayPlan = if (todayDuties.isEmpty()) plannedDuties
            .filter { it.date == today }
            .minByOrNull { it.startAt } else null
        val overnightPlan = if (todayDuties.isEmpty() && todayPlan == null) plannedDuties
            .filter { it.date < today && it.date !in savedDates && it.endAt > now.toEpochMilli() }
            .maxByOrNull { it.startAt } else null
        val futurePlan = if (todayDuties.isEmpty() && todayPlan == null && overnightPlan == null) plannedDuties
            .filter { it.date > today && it.date !in savedDates }
            .minWithOrNull(compareBy<PlannedDuty> { it.date }.thenBy { it.startAt }) else null

        val (label, time) = when {
            todayDuties.isNotEmpty() -> savedDutyPresentation(todayDuties)
            todayPlan != null -> plannedPresentation(todayPlan, zone, includeDate = false)
            overnightPlan != null -> plannedPresentation(overnightPlan, zone, includeDate = true)
            futurePlan != null -> plannedPresentation(futurePlan, zone, includeDate = true)
            else -> "Dziś wolne" to null
        }

        val dayLegs = todayDuties.flatMap { it.legs }.filterNot { it.isPassenger }
        val countedDistances = dayLegs.mapNotNull { it.distanceKm?.takeIf { km -> km.isFinite() && km >= 0.0 } }
        val kilometersLabel = if (distanceEnabled && countedDistances.isNotEmpty()) {
            KmFormat.format(countedDistances.sum())
        } else null
        val amount = if (distanceEnabled && amountsEnabled && rateGrosz > 0) {
            KilometerAmounts.forDuties(todayDuties, rateGrosz).takeIf { it.countedLegs > 0 }
        } else null
        val compactLabel = label.take(20).let { if (label.length > 20) "$it…" else it }
        val minutes = duties.asSequence()
            .filter { YearMonth.from(it.date) == month }
            .sumOf { it.calculatedDurationMinutes ?: it.dutyDurationMinutes.takeIf { value -> value > 0 } ?: 0 }

        return RailLogWidgetState(
            dateLabel = today.format(dateFormatter).replaceFirstChar { it.uppercase() },
            compactDateLabel = today.format(shortDateFormatter),
            nextDutyLabel = label,
            nextDutyTime = time,
            compactNextDutyLabel = compactLabel,
            compactNextDutyTime = time,
            workedMinutes = minutes,
            normMinutes = WorkingTimeNorm.resolveMinutes(month, customNormMinutes),
            todayKilometersLabel = kilometersLabel,
            todayAmountLabel = amount?.let { KilometerAmounts.format(it.grosze) }
        )
    }

    private fun savedDutyPresentation(duties: List<Duty>): Pair<String, String?> {
        val primary = duties.first()
        val base = primary.displayDutyCode ?: "Służba zapisana"
        val label = if (duties.size > 1) "$base · +${duties.size - 1}" else base
        return label to null
    }

    private fun plannedPresentation(plan: PlannedDuty, zone: ZoneId, includeDate: Boolean): Pair<String, String> {
        val label = when (plan.kind) {
            PlannedKind.RESERVE -> "Rezerwa"
            PlannedKind.DUTY -> {
                val shown = plan.displayName.removePrefix("Służba ").trim()
                val identifier = Regex("^[\\p{L}]*\\d[\\p{L}\\d/-]*").find(shown)?.value
                if (identifier != null && plan.displayName.startsWith("Służba ")) "Służba $identifier" else "Służba z planu"
            }
        }
        val date = if (includeDate) "${plan.date.format(shortDateFormatter)} · " else ""
        return label to "$date${plan.timeRange(zone)}"
    }
}
