package pl.raillog.app.presentation.yearreview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.createSavedStateHandle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pl.raillog.app.domain.insights.YearInReview
import pl.raillog.app.domain.insights.YearInReviewCalculator
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.repository.DutyRepository

data class YearReviewUiState(
    val isLoading: Boolean = true,
    val duties: List<Duty> = emptyList(),
    val availableYears: List<Int> = emptyList(),
    val selectedYear: Int? = null,
    val review: YearInReview? = null
)

class YearReviewViewModel(
    private val repository: DutyRepository,
    initialYear: Int? = null,
    private val savedStateHandle: SavedStateHandle? = null
) : ViewModel() {
    private val _uiState = MutableStateFlow(YearReviewUiState())
    val uiState: StateFlow<YearReviewUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getAllDuties().collect { duties ->
                val years = duties.map { it.date.year }.distinct().sortedDescending()
                val currentYear = _uiState.value.selectedYear
                val restoredYear = savedStateHandle?.get<Int>(KEY_SELECTED_YEAR)
                val year = when {
                    currentYear != null && currentYear in years -> currentYear
                    restoredYear != null && restoredYear in years -> restoredYear
                    initialYear != null && initialYear in years -> initialYear
                    else -> years.firstOrNull()
                }
                savedStateHandle?.set(KEY_SELECTED_YEAR, year)
                _uiState.value = YearReviewUiState(
                    isLoading = false,
                    duties = duties,
                    availableYears = years,
                    selectedYear = year,
                    review = year?.let { YearInReviewCalculator.calculate(duties, it) }
                )
            }
        }
    }

    fun selectYear(year: Int) {
        val state = _uiState.value
        if (year !in state.availableYears || year == state.selectedYear) return
        savedStateHandle?.set(KEY_SELECTED_YEAR, year)
        _uiState.value = state.copy(
            selectedYear = year,
            review = YearInReviewCalculator.calculate(state.duties, year)
        )
    }

    class Factory(
        private val repository: DutyRepository,
        private val initialYear: Int?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            YearReviewViewModel(repository, initialYear) as T

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
            YearReviewViewModel(
                repository = repository,
                initialYear = initialYear,
                savedStateHandle = extras.createSavedStateHandle()
            ) as T
    }

    private companion object {
        const val KEY_SELECTED_YEAR = "year_review_selected_year"
    }
}
