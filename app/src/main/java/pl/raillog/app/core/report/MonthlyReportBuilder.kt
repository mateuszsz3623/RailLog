package pl.raillog.app.core.report

import pl.raillog.app.core.util.WorkingTimeNorm
import pl.raillog.app.domain.distance.DistanceTotals
import pl.raillog.app.domain.model.Duty
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class MonthlyReportRow(
    val date: LocalDate,
    val dutyNumber: String,
    val startTime: String,
    val endTime: String,
    val workedMinutes: Int,
    val overtimeMinutes: Int,
    val route: String,
    val trains: String,
    val kilometers: Double?
)

data class MonthlyReportTotals(
    val dutyCount: Int,
    val workedMinutes: Int,
    val overtimeMinutes: Int,
    val kilometers: Double,
    val normHours: Int
)

data class MonthlyReport(
    val month: YearMonth,
    val rows: List<MonthlyReportRow>,
    val pages: List<List<MonthlyReportRow>>,
    val totals: MonthlyReportTotals,
    val includesKilometers: Boolean
)

object MonthlyReportBuilder {
    const val ROWS_PER_PAGE = 12

    fun build(month: YearMonth, duties: List<Duty>, distanceEnabled: Boolean): MonthlyReport {
        val monthDuties = duties.asSequence()
            .filter { YearMonth.from(it.date) == month }
            .sortedWith(compareBy<Duty> { it.date }.thenBy { it.startTime.orEmpty() }.thenBy { it.id })
            .toList()
        val rows = monthDuties.map { duty ->
            MonthlyReportRow(
                date = duty.date,
                dutyNumber = duty.dutyCode?.trim()?.takeIf(String::isNotEmpty) ?: "-",
                startTime = duty.startTime?.takeIf(String::isNotBlank) ?: "-",
                endTime = duty.endTime?.takeIf(String::isNotBlank) ?: "-",
                workedMinutes = (duty.calculatedDurationMinutes ?: duty.dutyDurationMinutes).coerceAtLeast(0),
                overtimeMinutes = duty.overtimeMinutes.coerceAtLeast(0),
                route = duty.displayRouteWithPassengers.takeUnless { it == "—" } ?: "-",
                trains = duty.displayTrains.takeUnless { it == "—" } ?: "-",
                kilometers = if (distanceEnabled) DistanceTotals.forDuty(duty).kilometers.takeIf {
                    duty.legs.any { leg -> !leg.isPassenger && leg.distanceKm != null }
                } else null
            )
        }
        val pages = if (rows.isEmpty()) listOf(emptyList()) else rows.chunked(ROWS_PER_PAGE)
        return MonthlyReport(
            month = month,
            rows = rows,
            pages = pages,
            totals = MonthlyReportTotals(
                dutyCount = monthDuties.size,
                workedMinutes = rows.sumOf { it.workedMinutes },
                overtimeMinutes = rows.sumOf { it.overtimeMinutes },
                kilometers = if (distanceEnabled) DistanceTotals.forMonth(monthDuties, month).kilometers else 0.0,
                normHours = WorkingTimeNorm.normHours(month)
            ),
            includesKilometers = distanceEnabled
        )
    }

    fun formatDuration(minutes: Int): String = "%d:%02d".format(Locale.ROOT, minutes / 60, minutes % 60)

    fun titleMonth(month: YearMonth): String = month.atDay(1)
        .format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale("pl")))
        .lowercase(Locale("pl"))
}
