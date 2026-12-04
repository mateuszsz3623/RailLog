package pl.raillog.app.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import pl.raillog.app.core.util.WorkingTimeNorm
import java.time.YearMonth
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.distance.DistanceTotals
import pl.raillog.app.domain.model.PlannedDuty
import pl.raillog.app.domain.model.StatisticsData
import pl.raillog.app.domain.repository.DutyRepository
import pl.raillog.app.domain.repository.PlanRepository

class DashboardViewModel(
    private val repository: DutyRepository,
    planRepository: PlanRepository
) : ViewModel() {

    val dashboardState: StateFlow<DashboardState> = combine(
        repository.getStatistics(),
        repository.getAllDuties()
    ) { statistics, duties -> DashboardState(statistics, duties, DistanceTotals.forMonth(duties, YearMonth.now()).kilometers, isLoading = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardState())

    val latestDuty: StateFlow<Duty?> = repository.getLatestDuty()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentMonthNormHours: Int = WorkingTimeNorm.normHours(YearMonth.now())
    fun sixMonthWorkedMinutes(statistics: StatisticsData, current: YearMonth = YearMonth.now()): List<Float> =
        buildSixMonthWorkedMinutes(statistics, current)

    val recentVehicles: StateFlow<List<String>> = repository.getRecentVehicles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Najbliższa służba z planu, dla której nie ma jeszcze zapisanej służby z tą datą. */
    val nextPlanned: StateFlow<PlannedDuty?> = combine(
        planRepository.getPlannedDuties(),
        repository.getAllDuties()
    ) { planned, duties ->
        val now = System.currentTimeMillis()
        val savedDates = duties.map { it.date }.toSet()
        planned.firstOrNull { it.endAt > now && it.date !in savedDates }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    class Factory(
        private val repository: DutyRepository,
        private val planRepository: PlanRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(repository, planRepository) as T
        }
    }
}

data class DashboardState(
    val statistics: StatisticsData = StatisticsData(),
    val duties: List<Duty> = emptyList(),
    val currentMonthKilometers: Double = 0.0,
    val isLoading: Boolean = true
)

internal fun buildSixMonthWorkedMinutes(statistics: StatisticsData, current: YearMonth): List<Float> =
    (5 downTo 0).map { offset ->
        val key = current.minusMonths(offset.toLong()).toString()
        statistics.monthlyHistory.firstOrNull { it.yearMonth == key }?.workedMinutes?.toFloat() ?: 0f
    }
