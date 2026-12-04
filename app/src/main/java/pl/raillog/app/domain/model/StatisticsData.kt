package pl.raillog.app.domain.model

data class SeriesStatItem(
    val series: String,
    val count: Int,
    val percentage: Float
)

data class RouteStatItem(
    val route: String,
    val count: Int,
    val kilometers: Double = 0.0
)

data class MonthStatItem(
    val yearMonth: String, // e.g. "2026-10"
    val displayMonth: String, // e.g. "Październik 2026"
    val dutiesCount: Int,
    val overtimeMinutes: Int,
    val workedMinutes: Int = 0,
    val kilometers: Double = 0.0,
    val legsWithoutDistance: Int = 0
)

data class StatisticsData(
    val totalDuties: Int = 0,
    val totalOvertimeMinutes: Int = 0,
    val currentMonthDuties: Int = 0,
    val currentMonthOvertimeMinutes: Int = 0,
    val totalWorkedMinutes: Int = 0,
    val currentMonthWorkedMinutes: Int = 0,
    val seriesRanking: List<SeriesStatItem> = emptyList(),
    val topRoutes: List<RouteStatItem> = emptyList(),
    val monthlyHistory: List<MonthStatItem> = emptyList(),
    /** Service counts from Monday to Sunday for the selected period. */
    val weekdayDistribution: List<Int> = List(7) { 0 },
    /** Mean duration among duties that have a stored or calculable duration. */
    val averageDutyMinutes: Int? = null,
    val totalKilometers: Double = 0.0,
    val legsWithoutDistance: Int = 0,
    val currentMonthKilometers: Double = 0.0,
    val allTimeKilometers: Double = 0.0
)
