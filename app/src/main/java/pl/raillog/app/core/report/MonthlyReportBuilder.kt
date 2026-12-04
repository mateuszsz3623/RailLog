package pl.raillog.app.core.report

import pl.raillog.app.core.util.WorkingTimeNorm
import pl.raillog.app.domain.distance.DistanceTotals
import pl.raillog.app.domain.distance.KilometerAmounts
import pl.raillog.app.domain.model.Duty
import java.math.BigInteger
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
    val kilometers: Double?,
    val vehicleSeries: String = "-",
    val amountGrosze: BigInteger? = null
)

data class MonthlyReportTotals(
    val dutyCount: Int,
    val workedMinutes: Int,
    val overtimeMinutes: Int,
    val kilometers: Double,
    val amountGrosze: BigInteger? = null,
    val normMinutes: Int
)

data class MonthlyReport(
    val month: YearMonth,
    val rows: List<MonthlyReportRow>,
    val pages: List<List<MonthlyReportRow>>,
    val totals: MonthlyReportTotals,
    val includesKilometers: Boolean,
    val includesAmounts: Boolean = false,
    val rateGrosz: Long = 45L
)

object MonthlyReportBuilder {
    const val ROWS_PER_PAGE = 12

    fun build(month: YearMonth, duties: List<Duty>, distanceEnabled: Boolean, amountsEnabled: Boolean = false, rateGrosz: Long = 45L, normMinutes: Int? = null): MonthlyReport {
        val monthDuties = duties.asSequence()
            .filter { YearMonth.from(it.date) == month }
            .sortedWith(compareBy<Duty> { it.date }.thenBy { it.startTime.orEmpty() }.thenBy { it.id })
            .toList()
        val calculateAmounts = distanceEnabled && amountsEnabled
        val rows = monthDuties.map { duty ->
            val fare = if (calculateAmounts) KilometerAmounts.forDuty(duty, rateGrosz).takeIf { it.countedLegs > 0 }?.grosze else null
            MonthlyReportRow(
                date = duty.date,
                dutyNumber = duty.dutyCode?.trim()?.takeIf(String::isNotEmpty) ?: "-",
                startTime = duty.startTime?.takeIf(String::isNotBlank) ?: "-",
                endTime = duty.endTime?.takeIf(String::isNotBlank) ?: "-",
                workedMinutes = (duty.calculatedDurationMinutes ?: duty.dutyDurationMinutes).coerceAtLeast(0),
                overtimeMinutes = duty.overtimeMinutes.coerceAtLeast(0),
                route = duty.displayRouteWithPassengers.takeUnless { it == "—" } ?: "-",
                trains = duty.displayTrains.takeUnless { it == "—" } ?: "-",
                vehicleSeries = duty.displayVehiclesSummary.takeUnless { it == "—" || it.isBlank() } ?: "-",
                kilometers = if (distanceEnabled) DistanceTotals.forDuty(duty).kilometers.takeIf {
                    duty.legs.any { leg -> !leg.isPassenger && leg.distanceKm != null }
                } else null,
                amountGrosze = fare
            )
        }
        val includeAmounts = calculateAmounts && rows.any { it.amountGrosze != null }
        val monthAmount = if (includeAmounts) rows.mapNotNull { it.amountGrosze }.fold(BigInteger.ZERO, BigInteger::add) else null
        val resolvedNormMinutes = WorkingTimeNorm.resolveMinutes(month, normMinutes)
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
                amountGrosze = monthAmount,
                normMinutes = resolvedNormMinutes
            ),
            includesKilometers = distanceEnabled,
            includesAmounts = includeAmounts,
            rateGrosz = rateGrosz
        )
    }

    fun formatDuration(minutes: Int): String = "%d:%02d".format(Locale.ROOT, minutes / 60, minutes % 60)

    fun formatNorm(minutes: Int): String = if (minutes % 60 == 0) "${minutes / 60} h" else "${minutes / 60} h ${minutes % 60} min"

    fun titleMonth(month: YearMonth): String = month.atDay(1)
        .format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale("pl")))
        .lowercase(Locale("pl"))
}
