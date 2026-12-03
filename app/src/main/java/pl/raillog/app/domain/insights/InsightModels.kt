package pl.raillog.app.domain.insights

import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

data class YearInReview(
    val year: Int,
    val dutyCount: Int,
    val workedMinutes: Int,
    val overtimeMinutes: Int,
    val nightCount: Int,
    val longestDutyMinutes: Int?,
    val earliestStart: LocalTime?,
    val mostFrequentSeries: String?,
    val uniqueVehicleCount: Int,
    val uniqueStationCount: Int,
    val mostFrequentRoute: String?,
    val busiestMonth: YearMonth?,
    val longestDutyDayStreak: Int,
    val firstDuty: LocalDate?,
    val kilometers: Double?,
    val longestLeg: LongestLeg?
)

data class LongestLeg(
    val startStation: String,
    val endStation: String,
    val kilometers: Double
)

data class VehicleCollection(
    val number: String,
    val firstDuty: LocalDate,
    val dutyCount: Int
)

data class SeriesCollection(
    val series: String,
    val firstDuty: LocalDate,
    val vehicles: List<VehicleCollection>
)

data class StationCollection(
    val station: String,
    val dutyCount: Int,
    val firstVisited: LocalDate
)

data class CollectionSummary(
    val series: List<SeriesCollection>,
    val stations: List<StationCollection>
)

enum class MilestoneCategory {
    DUTIES,
    SERIES,
    NIGHTS,
    HOURS,
    DISTANCE
}

data class Milestone(
    val category: MilestoneCategory,
    val threshold: Double,
    val achievedOn: LocalDate
)

data class MilestoneProgress(
    val category: MilestoneCategory,
    val nextThreshold: Double?,
    val progress: Double
)

data class Milestones(
    val achieved: List<Milestone>,
    val progress: List<MilestoneProgress>
)
