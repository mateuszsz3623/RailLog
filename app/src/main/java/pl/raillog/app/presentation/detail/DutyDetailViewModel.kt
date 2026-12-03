package pl.raillog.app.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.distance.DistanceTotal
import pl.raillog.app.domain.distance.DistanceTotals
import pl.raillog.app.domain.repository.DutyRepository

data class DutyDetailState(val duty: Duty? = null, val distance: DistanceTotal = DistanceTotal(0.0, 0), val isLoading: Boolean = true)

class DutyDetailViewModel(
    private val repository: DutyRepository,
    private val dutyId: Long,
    private val requestWidgetRefresh: () -> Unit = {}
) : ViewModel() {

    val detailState: StateFlow<DutyDetailState> = repository.getDutyById(dutyId)
        .map { DutyDetailState(duty = it, distance = it?.let(DistanceTotals::forDuty) ?: DistanceTotal(0.0, 0), isLoading = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DutyDetailState())

    private val _errorEvent = MutableSharedFlow<String>()
    val errorEvent = _errorEvent.asSharedFlow()

    fun deleteDuty(onDeleted: (Duty) -> Unit) {
        viewModelScope.launch {
            val toDelete = detailState.value.duty ?: return@launch
            try {
                repository.deleteDuty(dutyId)
                requestWidgetRefresh()
                onDeleted(toDelete)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _errorEvent.emit("Nie udało się usunąć służby")
            }
        }
    }

    class Factory(
        private val repository: DutyRepository,
        private val dutyId: Long,
        private val requestWidgetRefresh: () -> Unit = {}
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DutyDetailViewModel(repository, dutyId, requestWidgetRefresh) as T
        }
    }
}
