package pl.raillog.app.domain.insights

import pl.raillog.app.core.util.DutyTimeCalculator
import pl.raillog.app.core.util.VehicleStringParser
import pl.raillog.app.domain.distance.DistanceTotals
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

private const val UNKNOWN_SERIES = "—"
private const val MINUTES_PER_DAY = 24 * 60
private const val NIGHT_START = 22 * 60
private const val NIGHT_END = 6 * 60

private fun Duty.workMinutes(): Int =
    calculatedDurationMinutes ?: dutyDurationMinutes.coerceAtLeast(0)

private fun Duty.hasKnownDuration(): Boolean =
    calculatedDurationMinutes != null || dutyDurationMinutes > 0

private fun vehicleInstances(duty: Duty): List<Pair<String, String>> = buildList {
    if (duty.legs.none { it.isPassenger }) {
        val mainVehicle = VehicleStringParser.normalizeSeriesAndNumber(
            duty.vehicleSeries,
            duty.vehicleNumber
        )
        addVehicle(mainVehicle.first, mainVehicle.second)
    }

    duty.legs.forEach { leg ->
        if (leg.isPassenger) return@forEach
        val legVehicle = VehicleStringParser.normalizeSeriesAndNumber(
            leg.vehicleSeries,
            leg.vehicleNumber
        )
        addVehicle(legVehicle.first, legVehicle.second)
    }
}.distinct()

private fun MutableList<Pair<String, String>>.addVehicle(series: String, number: String) {
    val normalizedSeries = series.trim().uppercase()
    val normalizedNumber = number.trim()
    if (normalizedSeries.isNotBlank() && normalizedSeries != UNKNOWN_SERIES) {
        add(normalizedSeries to normalizedNumber)
    }
}

private fun Duty.vehicleSeries(): List<String> =
    vehicleInstances(this).map { it.first }.distinct()

private fun Duty.stations(): List<String> = legs
    .flatMap { leg -> listOf(leg.startStation.trim(), leg.endStation.trim()) }
    .filter { it.isNotBlank() }
    .distinct()

private fun Duty.hasNightOverlap(): Boolean {
    val startMinutes = DutyTimeCalculator.parseTimeToMinutes(startTime ?: return false)
        ?: return false
    val rawEndMinutes = DutyTimeCalculator.parseTimeToMinutes(endTime ?: return false)
        ?: return false
    val endMinutes = if (rawEndMinutes < startMinutes) {
        rawEndMinutes + MINUTES_PER_DAY
    } else {
        rawEndMinutes
    }
    if (endMinutes <= startMinutes) return false

    val nightWindows = listOf(
        0 to NIGHT_END,
        NIGHT_START to MINUTES_PER_DAY + NIGHT_END
    )
    return nightWindows.any { (windowStart, windowEnd) ->
        maxOf(startMinutes, windowStart) < minOf(endMinutes, windowEnd)
    }
}

object YearInReviewCalculator {
    fun calculate(duties: List<Duty>, year: Int): YearInReview {
        val yearDuties = duties
            .filter { it.date.year == year }
            .sortedWith(compareBy<Duty> { it.date }.thenBy { it.id })
        val seriesCounts = yearDuties
            .flatMap { it.vehicleSeries() }
            .groupingBy { it }
            .eachCount()
        val routeCounts = yearDuties
            .filter { duty -> duty.legs.any { it.startStation.isNotBlank() && it.endStation.isNotBlank() } }
            .map { it.displayRoute }
            .filter { it != UNKNOWN_SERIES && it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
        val knownDutiesByMonth = yearDuties.filter { it.hasKnownDuration() }.groupBy { YearMonth.from(it.date) }
        val monthWorkMinutes = knownDutiesByMonth.mapValues { (_, rows) -> rows.sumOf { it.workMinutes() } }
        val dates = yearDuties.map { it.date }.distinct().sorted()
        var currentStreak = 0
        var longestStreak = 0
        var previousDate: LocalDate? = null
        dates.forEach { date ->
            currentStreak = if (previousDate?.plusDays(1) == date) currentStreak + 1 else 1
            longestStreak = maxOf(longestStreak, currentStreak)
            previousDate = date
        }

        val distanceTotal = DistanceTotals.forYear(yearDuties, year)
        val hasRecordedDistance = yearDuties.any { duty -> duty.legs.any { !it.isPassenger && it.distanceKm != null } }
        val knownDurations = yearDuties.filter { it.hasKnownDuration() }
        val earliestStart = yearDuties
            .mapNotNull { duty ->
                val value = duty.startTime?.trim() ?: return@mapNotNull null
                val minutes = DutyTimeCalculator.parseTimeToMinutes(value) ?: return@mapNotNull null
                LocalTime.of(minutes / 60, minutes % 60)
            }
            .minOrNull()
        val longestLeg = yearDuties
            .flatMap { it.legs }
            .filter { leg ->
                !leg.isPassenger && leg.distanceKm != null && leg.startStation.isNotBlank() && leg.endStation.isNotBlank()
            }
            .sortedWith(
                compareByDescending<DutyLeg> { it.distanceKm }
                    .thenBy { it.startStation.trim() }
                    .thenBy { it.endStation.trim() }
            )
            .firstOrNull()
            ?.let { leg ->
                val distanceKm = leg.distanceKm ?: return@let null
                LongestLeg(
                    startStation = leg.startStation.trim(),
                    endStation = leg.endStation.trim(),
                    kilometers = distanceKm
                )
            }

        return YearInReview(
            year = year,
            dutyCount = yearDuties.size,
            workedMinutes = yearDuties.sumOf { it.workMinutes() },
            overtimeMinutes = yearDuties.sumOf { it.overtimeMinutes },
            nightCount = yearDuties.count { it.hasNightOverlap() },
            longestDutyMinutes = knownDurations.maxOfOrNull { it.workMinutes() },
            earliestStart = earliestStart,
            mostFrequentSeries = seriesCounts.entries
                .sortedWith(
                    compareByDescending<Map.Entry<String, Int>> { it.value }
                        .thenBy { it.key }
                )
                .firstOrNull()
                ?.key,
            uniqueVehicleCount = yearDuties
                .flatMap { vehicleInstances(it) }
                .filter { (_, number) -> number.isNotBlank() }
                .distinct()
                .size,
            uniqueStationCount = yearDuties.flatMap { it.stations() }.distinct().size,
            mostFrequentRoute = routeCounts.entries
                .sortedWith(
                    compareByDescending<Map.Entry<String, Int>> { it.value }
                        .thenBy { it.key }
                )
                .firstOrNull()
                ?.key
                ?.let { route ->
                    val passengerCount = yearDuties.count { duty ->
                        duty.displayRoute == route && duty.legs.any { it.isPassenger }
                    }
                    if (passengerCount > 0) "$route · PAS: $passengerCount" else route
                },
            busiestMonth = monthWorkMinutes.entries
                .sortedWith(
                    compareByDescending<Map.Entry<YearMonth, Int>> { it.value }
                        .thenBy { it.key }
                )
                .firstOrNull()
                ?.key,
            longestDutyDayStreak = longestStreak,
            firstDuty = yearDuties.firstOrNull()?.date,
            kilometers = if (hasRecordedDistance) distanceTotal.kilometers else null,
            longestLeg = longestLeg
        )
    }
}

object CollectionCalculator {
    fun calculate(duties: List<Duty>): CollectionSummary {
        val orderedDuties = duties.sortedWith(compareBy<Duty> { it.date }.thenBy { it.id })
        val seriesRows = linkedMapOf<String, MutableSeriesRow>()
        val stationRows = linkedMapOf<String, MutableStationRow>()

        orderedDuties.forEach { duty ->
            val instances = vehicleInstances(duty)
            instances.map { it.first }.distinct().forEach { series ->
                val seriesRow = seriesRows.getOrPut(series) { MutableSeriesRow(duty.date) }
                instances
                    .filter { (instanceSeries, number) ->
                        instanceSeries == series && number.isNotBlank()
                    }
                    .map { it.second }
                    .distinct()
                    .forEach { number ->
                        val vehicleRow = seriesRow.vehicles.getOrPut(number) {
                            MutableVehicleRow(firstDuty = duty.date)
                        }
                        vehicleRow.dutyCount++
                    }
            }

            duty.stations().forEach { station ->
                val row = stationRows.getOrPut(station) { MutableStationRow(duty.date) }
                row.dutyCount++
            }
        }

        val series = seriesRows.map { (name, row) ->
            SeriesCollection(
                series = name,
                firstDuty = row.firstDuty,
                vehicles = row.vehicles.map { (number, vehicleRow) ->
                    VehicleCollection(
                        number = number,
                        firstDuty = vehicleRow.firstDuty,
                        dutyCount = vehicleRow.dutyCount
                    )
                }.sortedBy { it.number }
            )
        }.sortedBy { it.series }
        val stations = stationRows.map { (name, row) ->
            StationCollection(name, row.dutyCount, row.firstVisited)
        }.sortedBy { it.station }

        return CollectionSummary(series = series, stations = stations)
    }

    private data class MutableSeriesRow(
        val firstDuty: LocalDate,
        val vehicles: MutableMap<String, MutableVehicleRow> = linkedMapOf()
    )

    private data class MutableVehicleRow(
        val firstDuty: LocalDate,
        var dutyCount: Int = 0
    )

    private data class MutableStationRow(
        val firstVisited: LocalDate,
        var dutyCount: Int = 0
    )
}

object MilestonesCalculator {
    private val thresholds = linkedMapOf(
        MilestoneCategory.DUTIES to listOf(1.0, 10.0, 50.0, 100.0, 250.0, 500.0),
        MilestoneCategory.SERIES to listOf(5.0, 10.0, 20.0),
        MilestoneCategory.NIGHTS to listOf(1.0),
        MilestoneCategory.HOURS to listOf(1000.0),
        MilestoneCategory.DISTANCE to listOf(1000.0, 10000.0, 50000.0, 100000.0)
    )

    fun calculate(duties: List<Duty>, distanceEnabled: Boolean): Milestones {
        val orderedDuties = duties.sortedWith(compareBy<Duty> { it.date }.thenBy { it.id })
        val activeThresholds = if (distanceEnabled) thresholds else thresholds - MilestoneCategory.DISTANCE
        val values = mutableMapOf<MilestoneCategory, Double>()
        val achieved = mutableListOf<Milestone>()
        val seenSeries = mutableSetOf<String>()
        var dutyCount = 0
        var nightCount = 0
        var workedMinutes = 0
        var kilometers = 0.0

        orderedDuties.forEach { duty ->
            dutyCount++
            seenSeries.addAll(duty.vehicleSeries())
            if (duty.hasNightOverlap()) nightCount++
            workedMinutes += duty.workMinutes()
            kilometers += DistanceTotals.forDuty(duty).kilometers

            values[MilestoneCategory.DUTIES] = dutyCount.toDouble()
            values[MilestoneCategory.SERIES] = seenSeries.size.toDouble()
            values[MilestoneCategory.NIGHTS] = nightCount.toDouble()
            values[MilestoneCategory.HOURS] = workedMinutes / 60.0
            values[MilestoneCategory.DISTANCE] = kotlin.math.round(kilometers * 10.0) / 10.0

            activeThresholds.forEach { (category, categoryThresholds) ->
                categoryThresholds.forEach { threshold ->
                    val alreadyAchieved = achieved.any { milestone ->
                        milestone.category == category && milestone.threshold == threshold
                    }
                    if (!alreadyAchieved && (values[category] ?: 0.0) >= threshold) {
                        achieved += Milestone(category, threshold, duty.date)
                    }
                }
            }
        }

        val progress = activeThresholds.map { (category, categoryThresholds) ->
            val value = values[category] ?: 0.0
            val nextThreshold = categoryThresholds.firstOrNull { it > value }
            val fraction = nextThreshold?.let { (value / it).coerceIn(0.0, 1.0) } ?: 1.0
            MilestoneProgress(category, nextThreshold, fraction)
        }
        return Milestones(achieved = achieved, progress = progress)
    }
}
