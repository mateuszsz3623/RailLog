package pl.raillog.app.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.update
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.distance.DistanceTotals
import pl.raillog.app.domain.model.DutyFilter
import pl.raillog.app.domain.model.DutyFilterType
import pl.raillog.app.domain.model.StationKnowledge
import pl.raillog.app.domain.model.VehicleKnowledge
import pl.raillog.app.domain.repository.DutyRepository
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class HistoryTab {
    DUTIES,
    KNOWLEDGE
}

enum class KnowledgeType {
    STATIONS,
    VEHICLES
}

sealed interface HistoryDeleteEvent {
    data class Deleted(val duty: Duty) : HistoryDeleteEvent
    data object Failed : HistoryDeleteEvent
}

data class MonthGroup(
    val yearMonth: String,
    val displayMonth: String,
    val duties: List<Duty>,
    val totalOvertimeMinutes: Int,
    val kilometers: Double = 0.0
)

data class HistoryDutiesState(
    val groups: List<MonthGroup> = emptyList(),
    val dutyKilometers: Map<Long, Double> = emptyMap(),
    val isLoading: Boolean = true
)

class HistoryViewModel(
    private val repository: DutyRepository,
    private val requestWidgetRefresh: () -> Unit = {}
) : ViewModel() {

    private val _deleteEvents = MutableSharedFlow<HistoryDeleteEvent>(extraBufferCapacity = 1)
    val deleteEvents = _deleteEvents.asSharedFlow()

    private val _currentTab = MutableStateFlow(HistoryTab.DUTIES)
    val currentTab: StateFlow<HistoryTab> = _currentTab.asStateFlow()

    private val _knowledgeType = MutableStateFlow(KnowledgeType.STATIONS)
    val knowledgeType: StateFlow<KnowledgeType> = _knowledgeType.asStateFlow()

    private val _knowledgeQuery = MutableStateFlow("")
    val knowledgeQuery: StateFlow<String> = _knowledgeQuery.asStateFlow()

    private val _filterState = MutableStateFlow(DutyFilter())
    val filterState: StateFlow<DutyFilter> = _filterState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val dutiesState: StateFlow<HistoryDutiesState> = _filterState
        .flatMapLatest { filter ->
            flow {
                emit(HistoryDutiesState(isLoading = true))
                repository.getFilteredDuties(filter).collect { duties ->
                    val formatter = DateTimeFormatter.ofPattern("LLLL yyyy", Locale("pl"))
                    val groups = duties.groupBy { "${it.date.year}-${it.date.monthValue.toString().padStart(2, '0')}" }
                        .map { (ym, monthDuties) ->
                            val sample = monthDuties.first().date
                            MonthGroup(
                                yearMonth = ym,
                                displayMonth = sample.format(formatter).replaceFirstChar { it.uppercase() },
                                duties = monthDuties,
                                totalOvertimeMinutes = monthDuties.sumOf { it.overtimeMinutes },
                                kilometers = DistanceTotals.total(monthDuties).kilometers
                            )
                        }
                    emit(HistoryDutiesState(groups, duties.associate { it.id to DistanceTotals.forDuty(it).kilometers }, isLoading = false))
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryDutiesState())

    /** Unfiltered source for collection and milestone summaries shown on the knowledge card. */
    val allDuties: StateFlow<List<Duty>> = repository.getAllDuties()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val stationKnowledgeList: StateFlow<List<StationKnowledge>> = _knowledgeQuery
        .flatMapLatest { query ->
            repository.getStationKnowledge(query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val vehicleKnowledgeList: StateFlow<List<VehicleKnowledge>> = _knowledgeQuery
        .flatMapLatest { query ->
            repository.getVehicleKnowledge(query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setTab(tab: HistoryTab) {
        _currentTab.value = tab
    }

    fun setKnowledgeType(type: KnowledgeType) {
        _knowledgeType.value = type
    }

    fun onKnowledgeQueryChanged(query: String) {
        _knowledgeQuery.value = query
    }

    fun onSearchQueryChanged(query: String) {
        _filterState.update { it.copy(query = query) }
    }

    fun onFilterTypeChanged(type: DutyFilterType) {
        _filterState.update { it.copy(filterType = type) }
    }

    fun deleteDuty(duty: Duty) {
        viewModelScope.launch {
            try {
                repository.deleteDuty(duty.id)
                requestWidgetRefresh()
                _deleteEvents.emit(HistoryDeleteEvent.Deleted(duty))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _deleteEvents.emit(HistoryDeleteEvent.Failed)
            }
        }
    }

    suspend fun restoreDuty(duty: Duty) = repository.restoreDuty(duty)

    class Factory(
        private val repository: DutyRepository,
        private val requestWidgetRefresh: () -> Unit = {}
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(repository, requestWidgetRefresh) as T
        }
    }
}
