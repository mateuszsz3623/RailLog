package pl.raillog.app.presentation.dutyform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pl.raillog.app.core.database.entity.LocalDateSerializer
import pl.raillog.app.core.util.DutyTimeCalculator
import pl.raillog.app.core.util.VehicleStringParser
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import pl.raillog.app.domain.repository.DutyRepository
import pl.raillog.app.domain.repository.PlanRepository
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.domain.distance.KmFormat
import pl.raillog.app.domain.distance.RouteKey
import java.time.LocalDate

@Serializable
data class LegFormState(
    val startStation: String = "",
    val endStation: String = "",
    val trainNumber: String = "",
    val vehicle: String = "",
    val distanceKm: String = "",
    val distanceFromMemory: Boolean = false,
    val distanceEdited: Boolean = false,
    val isPassenger: Boolean = false
)

@Serializable
data class DutyFormState(
    val dutyId: Long = 0L,
    val createdAt: Long = 0L,
    @Serializable(with = LocalDateSerializer::class)
    val date: LocalDate = LocalDate.now(),
    val legacyVehicleSeries: String? = null,
    val legacyVehicleNumber: String? = null,
    val startTime: String = "",
    val endTime: String = "",
    val legs: List<LegFormState> = listOf(LegFormState()),
    val overtimeHours: String = "",
    val overtimeMinutes: String = "",
    val isWholeDutyOvertime: Boolean = false,
    val notes: String = "",
    val additionalNotes: String = "",
    val dutyCode: String = "",
    // Planowy czas służby (gdy formularz otwarty z planu), do podpowiedzi o dłuższej służbie
    val plannedDurationMinutes: Int = 0,
    @Transient
    val isSaving: Boolean = false,
    @Transient
    val hasAttemptedSave: Boolean = false
) {
    val calculatedDurationMinutes: Int?
        get() = DutyTimeCalculator.calculateDurationMinutes(startTime, endTime)

    val displayDuration: String?
        get() = calculatedDurationMinutes?.let { DutyTimeCalculator.formatDuration(it) }

    /** „Planowo 11 h 24 min · dłużej o 25 min” – tylko podpowiedź, nadgodzin nie ustawia. */
    val plannedHint: String?
        get() {
            val actual = calculatedDurationMinutes ?: return null
            if (plannedDurationMinutes <= 0 || actual <= plannedDurationMinutes) return null
            return "Planowo ${DutyTimeCalculator.formatDuration(plannedDurationMinutes)} · " +
                "dłużej o ${DutyTimeCalculator.formatDuration(actual - plannedDurationMinutes)}"
        }

    val totalOvertimeMinutes: Int
        get() {
            if (isWholeDutyOvertime) {
                return calculatedDurationMinutes ?: 0
            }
            val h = overtimeHours.toIntOrNull() ?: 0
            val m = overtimeMinutes.toIntOrNull() ?: 0
            return (h * 60 + m).coerceAtLeast(0)
        }
}

class DutyFormViewModel(
    private val repository: DutyRepository,
    private val planRepository: PlanRepository,
    private val savedStateHandle: SavedStateHandle,
    private val initialDutyId: Long = 0L,
    private val prefilledVehicle: String? = null,
    private val plannedId: Long = 0L,
    private val initialDate: LocalDate? = null,
    private val duplicateId: Long = 0L,
    private val preferences: AppPreferences? = null,
    private val requestReminderRefresh: () -> Unit = {}
) : ViewModel() {

    private val draftJson = Json { ignoreUnknownKeys = true }

    private val baseState = DutyFormState(
        dutyId = initialDutyId,
        legs = if (!prefilledVehicle.isNullOrBlank()) {
            listOf(LegFormState(vehicle = prefilledVehicle))
        } else {
            listOf(LegFormState())
        },
        date = if (initialDutyId == 0L) initialDate ?: LocalDate.now() else LocalDate.now()
    )

    // Stan początkowy (po wczytaniu z bazy / prefill) do wykrywania niezapisanych zmian
    private val initialState = MutableStateFlow(restoreState(KEY_INITIAL) ?: baseState)
    private val restoredDraft: DutyFormState? = restoreState(KEY_DRAFT)

    private val _uiState = MutableStateFlow(restoredDraft ?: baseState)
    val uiState: StateFlow<DutyFormState> = _uiState.asStateFlow()

    val isDirty: StateFlow<Boolean> = combineDirty()

    private var draftEnabled = true

    private val _saveSuccessEvent = MutableSharedFlow<Unit>()
    val saveSuccessEvent: SharedFlow<Unit> = _saveSuccessEvent.asSharedFlow()

    private val _errorEvent = MutableSharedFlow<String>()
    val errorEvent: SharedFlow<String> = _errorEvent.asSharedFlow()

    val frequentSeries: StateFlow<List<String>> = repository.getFrequentVehicleSeries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("EU160", "EU200", "EP09", "ED250", "ET42", "EN57"))

    val recentVehicles: StateFlow<List<String>> = repository.getRecentVehicles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentRoutes: StateFlow<List<List<String>>> = repository.getRecentRoutes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val distanceEnabled: StateFlow<Boolean> = preferences?.distanceEnabledFlow
        ?: MutableStateFlow(false)
    private val routeDistances = repository.observeRouteDistanceMemory()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val latestDuty: StateFlow<Duty?> = repository.getLatestDuty()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun getStationSuggestions(prefix: String) = repository.getStationSuggestions(prefix)

    fun copyLastDutyLegs() {
        val source = latestDuty.value?.legs.orEmpty()
        if (source.isEmpty()) return
        _uiState.update { current ->
            current.copy(legs = source.map(DutyLeg::toLegFormState))
        }
    }

    init {
        if (restoredDraft == null && initialDutyId > 0L) {
            loadExistingDuty(initialDutyId)
        } else if (restoredDraft == null && plannedId > 0L) {
            prefillFromPlan(plannedId)
        } else if (restoredDraft == null && duplicateId > 0L) {
            prefillDuplicate(duplicateId)
        }
        kotlinx.coroutines.flow.combine(_uiState, routeDistances, distanceEnabled) { _, memory, enabled ->
            memory to enabled
        }.onEach { (memory, enabled) ->
            _uiState.update { current -> suggestRouteDistances(current, memory, enabled) }
        }.launchIn(viewModelScope)
        _uiState.onEach { state ->
            if (draftEnabled) {
                savedStateHandle[KEY_DRAFT] = draftJson.encodeToString(state)
            }
        }.launchIn(viewModelScope)
        initialState.onEach { state ->
            if (draftEnabled) {
                savedStateHandle[KEY_INITIAL] = draftJson.encodeToString(state)
            }
        }.launchIn(viewModelScope)
    }

    private fun restoreState(key: String): DutyFormState? {
        val raw = savedStateHandle.get<String>(key) ?: return null
        return try {
            draftJson.decodeFromString<DutyFormState>(raw)
        } catch (e: Exception) {
            null
        }
    }

    private fun combineDirty(): StateFlow<Boolean> =
        kotlinx.coroutines.flow.combine(_uiState, initialState) { current, initial ->
            fun comparable(state: DutyFormState) = state.copy(
                isSaving = false,
                hasAttemptedSave = false,
                legs = state.legs.map { if (it.distanceFromMemory && !it.distanceEdited) it.copy(distanceKm = "", distanceFromMemory = false, distanceEdited = false) else it }
            )
            comparable(current) != comparable(initial)
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            _uiState.value.copy(isSaving = false, hasAttemptedSave = false) !=
                initialState.value.copy(isSaving = false, hasAttemptedSave = false)
        )

    private fun prefillFromPlan(id: Long) {
        viewModelScope.launch {
            val planned = planRepository.getPlannedById(id) ?: return@launch
            val prefilled = _uiState.value.copy(
                date = planned.date,
                startTime = planned.startTime(),
                endTime = planned.endTime(),
                dutyCode = planned.formDutyCode,
                plannedDurationMinutes = planned.durationMinutes
            )
            _uiState.value = prefilled
            initialState.value = prefilled
        }
    }

    private fun prefillDuplicate(id: Long) {
        viewModelScope.launch {
            val source = repository.getDutyByIdDirect(id) ?: return@launch
            val copiedLegs = source.legs.map(DutyLeg::toLegFormState).ifEmpty { listOf(LegFormState()) }
            val duplicated = _uiState.value.copy(
                dutyId = 0L,
                createdAt = 0L,
                date = LocalDate.now(),
                startTime = "",
                endTime = "",
                legs = copiedLegs,
                overtimeHours = "",
                overtimeMinutes = "",
                isWholeDutyOvertime = false,
                notes = "",
                additionalNotes = "",
                dutyCode = "",
                plannedDurationMinutes = 0,
                legacyVehicleSeries = null,
                legacyVehicleNumber = null
            )
            _uiState.value = duplicated
            initialState.value = duplicated
        }
    }

    private fun loadExistingDuty(id: Long) {
        viewModelScope.launch {
            val duty = repository.getDutyByIdDirect(id) ?: return@launch
            val formLegs = if (duty.legs.isNotEmpty()) {
                duty.legs.map { leg ->
                    val legVehicle = if (!leg.vehicleSeries.isNullOrBlank() || !leg.vehicleNumber.isNullOrBlank()) {
                        leg.displayVehicle
                    } else if (!leg.isPassenger && duty.legs.size == 1 && (!duty.vehicleSeries.isNullOrBlank() || !duty.vehicleNumber.isNullOrBlank())) {
                        VehicleStringParser.format(duty.vehicleSeries, duty.vehicleNumber)
                    } else {
                        ""
                    }
                    leg.toLegFormState().copy(vehicle = if (legVehicle != "—") legVehicle else "")
                }
            } else {
                val legacyVeh = VehicleStringParser.format(duty.vehicleSeries, duty.vehicleNumber)
                listOf(LegFormState(vehicle = if (legacyVeh != "—") legacyVeh else ""))
            }

            val otTotal = duty.overtimeMinutes
            val otH = if (otTotal > 0) (otTotal / 60).toString() else ""
            val otM = if (otTotal > 0) (otTotal % 60).toString() else ""

            val loaded = _uiState.value.copy(
                    dutyId = duty.id,
                    createdAt = duty.createdAt,
                    date = duty.date,
                    legacyVehicleSeries = duty.vehicleSeries,
                    legacyVehicleNumber = duty.vehicleNumber,
                    startTime = duty.startTime ?: "",
                    endTime = duty.endTime ?: "",
                    legs = formLegs,
                    overtimeHours = otH,
                    overtimeMinutes = otM,
                    isWholeDutyOvertime = duty.isWholeDutyOvertime,
                    notes = duty.notes ?: "",
                    additionalNotes = duty.additionalNotes ?: "",
                    dutyCode = duty.dutyCode ?: ""
                )
            _uiState.value = loaded
            initialState.value = loaded
        }
    }

    fun onDateChanged(newDate: LocalDate) {
        _uiState.update { it.copy(date = newDate) }
    }

    fun onStartTimeChanged(time: String) {
        _uiState.update { it.copy(startTime = time.trim()) }
    }

    fun onEndTimeChanged(time: String) {
        _uiState.update { it.copy(endTime = time.trim()) }
    }

    /** Wywoływane przy utracie fokusu: poprawny wpis zamienia na "HH:mm", błędny zostawia. */
    fun normalizeTimes() {
        _uiState.update { current ->
            current.copy(
                startTime = DutyTimeCalculator.normalizeTimeInput(current.startTime) ?: current.startTime,
                endTime = DutyTimeCalculator.normalizeTimeInput(current.endTime) ?: current.endTime
            )
        }
    }

    // --- LEGS MANAGEMENT ---

    fun addLeg() {
        _uiState.update { current ->
            val prevLeg = current.legs.lastOrNull()
            val prevEnd = prevLeg?.endStation?.trim() ?: ""
            // Sensible ergonomics: next leg starts at previous end station, optionally keeps vehicle
            val newLeg = LegFormState(
                startStation = prevEnd,
                vehicle = prevLeg?.takeUnless { it.isPassenger }?.vehicle?.trim() ?: ""
            )
            current.copy(legs = current.legs + newLeg)
        }
    }

    fun updateLeg(index: Int, leg: LegFormState) {
        _uiState.update { current ->
            val updated = current.legs.toMutableList()
            if (index in updated.indices) {
                val old = updated[index]
                val stationsChanged = old.startStation != leg.startStation || old.endStation != leg.endStation
                updated[index] = if (!leg.isPassenger && stationsChanged && distanceEnabled.value && !old.distanceEdited && (old.distanceFromMemory || old.distanceKm.isBlank())) {
                    val km = RouteKey.of(leg.startStation, leg.endStation)?.let(routeDistances.value::get)
                    leg.copy(
                        distanceKm = km?.toString()?.replace('.', ',') ?: "",
                        distanceFromMemory = km != null,
                        distanceEdited = false
                    )
                } else leg.copy(distanceKm = old.distanceKm, distanceEdited = old.distanceEdited, distanceFromMemory = old.distanceFromMemory)
            }
            current.copy(legs = updated)
        }
    }

    fun onDistanceChanged(index: Int, value: String) {
        _uiState.update { current ->
            val updated = current.legs.toMutableList()
            if (index in updated.indices) updated[index] = updated[index].copy(distanceKm = value, distanceEdited = true, distanceFromMemory = false)
            current.copy(legs = updated)
        }
    }

    fun totalDistanceKm(state: DutyFormState = _uiState.value): Double =
        state.legs.filterNot { it.isPassenger }.sumOf { KmFormat.parse(it.distanceKm) ?: 0.0 }

    fun removeLeg(index: Int) {
        _uiState.update { current ->
            if (current.legs.size <= 1) return@update current
            val updated = current.legs.toMutableList()
            if (index in updated.indices) {
                updated.removeAt(index)
            }
            current.copy(legs = updated)
        }
    }

    fun swapLegStations(index: Int) {
        _uiState.update { current ->
            val updated = current.legs.toMutableList()
            if (index in updated.indices) {
                val leg = updated[index]
                updated[index] = leg.copy(startStation = leg.endStation, endStation = leg.startStation)
            }
            current.copy(legs = updated)
        }
    }

    fun applyRouteToFirstLeg(route: List<String>) {
        if (route.size >= 2) {
            _uiState.value.legs.firstOrNull()?.let { leg ->
                updateLeg(0, leg.copy(startStation = route[0], endStation = route[1]))
            }
        }
    }

    // --- OVERTIME MANAGEMENT ---

    fun onOvertimeHoursChanged(hours: String) {
        val filtered = hours.filter { it.isDigit() }
        _uiState.update { it.copy(overtimeHours = filtered, isWholeDutyOvertime = false) }
    }

    fun onOvertimeMinutesChanged(minutes: String) {
        val filtered = minutes.filter { it.isDigit() }
        _uiState.update { it.copy(overtimeMinutes = filtered, isWholeDutyOvertime = false) }
    }

    fun setWholeDutyOvertime(enabled: Boolean) {
        _uiState.update { current ->
            if (enabled) {
                val dur = current.calculatedDurationMinutes
                if (dur != null && dur > 0) {
                    val h = dur / 60
                    val m = dur % 60
                    current.copy(isWholeDutyOvertime = true, overtimeHours = h.toString(), overtimeMinutes = m.toString())
                } else {
                    current.copy(isWholeDutyOvertime = true)
                }
            } else {
                current.copy(isWholeDutyOvertime = false)
            }
        }
    }

    fun adjustOvertime(hoursDelta: Int, minutesDelta: Int) {
        _uiState.update { current ->
            val curH = current.overtimeHours.toIntOrNull() ?: 0
            val curM = current.overtimeMinutes.toIntOrNull() ?: 0
            val totalM = (curH * 60 + curM + hoursDelta * 60 + minutesDelta).coerceAtLeast(0)
            val newH = totalM / 60
            val newM = totalM % 60
            current.copy(
                overtimeHours = if (newH > 0 || totalM > 0) newH.toString() else "",
                overtimeMinutes = if (newM > 0 || totalM > 0) newM.toString() else "",
                isWholeDutyOvertime = false
            )
        }
    }

    fun resetOvertime() {
        _uiState.update { it.copy(overtimeHours = "", overtimeMinutes = "", isWholeDutyOvertime = false) }
    }

    fun onDutyCodeChanged(code: String) {
        _uiState.update { it.copy(dutyCode = code.uppercase()) }
    }

    fun onNotesChanged(notes: String) {
        _uiState.update { it.copy(notes = notes) }
    }

    fun onAdditionalNotesChanged(notes: String) {
        _uiState.update { it.copy(additionalNotes = notes) }
    }

    fun saveDuty() {
        if (_uiState.value.isSaving) return
        normalizeTimes()
        _uiState.update { it.copy(hasAttemptedSave = true) }
        val current = _uiState.value
        val validationState = current.copy(legs = current.legs.map { leg ->
            if (leg.isPassenger || !distanceEnabled.value) leg.copy(distanceKm = "") else leg
        })
        val validationErrors = validateDutyForm(validationState)
        if (validationErrors.isNotEmpty()) {
            viewModelScope.launch { _errorEvent.emit(validationErrors.first().message) }
            return
        }

        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            try {
                val domainLegs = current.legs
                    .filter { leg ->
                        if (leg.isPassenger) leg.startStation.isNotBlank() || leg.endStation.isNotBlank()
                        else leg.startStation.isNotBlank() || leg.endStation.isNotBlank() || leg.trainNumber.isNotBlank() ||
                            leg.vehicle.isNotBlank() || KmFormat.parse(leg.distanceKm) != null
                    }
                    .map { it.toDutyLeg(distanceEnabled.value) }

                // Derive entity-level fallback vehicle series/number from the first leg with vehicle,
                // or retain existing legacy series/number so historical integrity is maintained
                val (finalSeries, finalNumber) = dutyVehicleFallback(
                    domainLegs,
                    current.legacyVehicleSeries,
                    current.legacyVehicleNumber
                )

                val now = System.currentTimeMillis()
                val duty = Duty(
                    id = current.dutyId,
                    date = current.date,
                    vehicleSeries = finalSeries,
                    vehicleNumber = finalNumber,
                    startTime = current.startTime.ifBlank { null },
                    endTime = current.endTime.ifBlank { null },
                    dutyDurationMinutes = current.calculatedDurationMinutes ?: 0,
                    legs = domainLegs,
                    overtimeMinutes = current.totalOvertimeMinutes,
                    isWholeDutyOvertime = current.isWholeDutyOvertime,
                    notes = current.notes.ifBlank { null },
                    additionalNotes = current.additionalNotes.ifBlank { null },
                    dutyCode = current.dutyCode.trim().ifBlank { null },
                    createdAt = if (current.dutyId > 0L && current.createdAt > 0L) current.createdAt else now,
                    updatedAt = now
                )

                repository.saveDuty(duty)
                requestReminderRefresh()
                // Zapisane: szkic nie jest już potrzebny
                draftEnabled = false
                savedStateHandle.remove<String>(KEY_DRAFT)
                savedStateHandle.remove<String>(KEY_INITIAL)
                _uiState.update { it.copy(isSaving = false) }
                _saveSuccessEvent.emit(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false) }
                _errorEvent.emit("Nie udało się zapisać służby: ${e.localizedMessage ?: e.javaClass.simpleName}")
            }
        }
    }

    companion object {
        private const val KEY_DRAFT = "draft"
        private const val KEY_INITIAL = "initial"

        fun factory(
            repository: DutyRepository,
            planRepository: PlanRepository,
            dutyId: Long = 0L,
            prefilledVehicle: String? = null,
            plannedId: Long = 0L,
            initialDate: LocalDate? = null,
            duplicateId: Long = 0L,
            preferences: AppPreferences? = null,
            requestReminderRefresh: () -> Unit = {}
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                DutyFormViewModel(repository, planRepository, createSavedStateHandle(), dutyId, prefilledVehicle, plannedId, initialDate, duplicateId, preferences, requestReminderRefresh)
            }
        }
    }
}

internal fun distanceForPersistence(leg: LegFormState, distanceEnabled: Boolean): Double? =
    if (leg.isPassenger || (!distanceEnabled && leg.distanceFromMemory)) null else KmFormat.parse(leg.distanceKm)

internal fun dutyVehicleFallback(
    legs: List<DutyLeg>,
    legacySeries: String?,
    legacyNumber: String?
): Pair<String?, String?> {
    val firstLegWithVehicle = legs.firstOrNull { !it.isPassenger && !it.vehicleSeries.isNullOrBlank() }
    if (legs.any { it.isPassenger }) {
        return firstLegWithVehicle?.vehicleSeries to firstLegWithVehicle?.vehicleNumber
    }
    return (firstLegWithVehicle?.vehicleSeries ?: legacySeries?.ifBlank { null }) to
        (firstLegWithVehicle?.vehicleNumber ?: legacyNumber?.ifBlank { null })
}

internal fun LegFormState.toDutyLeg(distanceEnabled: Boolean): DutyLeg {
    val (series, number) = if (isPassenger) null to null
    else VehicleStringParser.normalizeSeriesAndNumber(vehicle, null)
    return DutyLeg(
        startStation = startStation.trim(),
        endStation = endStation.trim(),
        trainNumber = if (isPassenger) "" else trainNumber.trim().uppercase(),
        vehicleSeries = series?.ifBlank { null },
        vehicleNumber = number?.ifBlank { null },
        distanceKm = distanceForPersistence(this, distanceEnabled),
        isPassenger = isPassenger
    )
}

internal fun suggestRouteDistances(
    state: DutyFormState,
    memory: Map<String, Double>,
    enabled: Boolean
): DutyFormState {
    if (!enabled) return state
    val legs = state.legs.map { leg ->
        if (leg.isPassenger || leg.distanceKm.isNotBlank() || leg.distanceEdited) leg
        else RouteKey.of(leg.startStation, leg.endStation)?.let(memory::get)?.let { km ->
            leg.copy(distanceKm = km.toString().replace('.', ','), distanceFromMemory = true)
        } ?: leg
    }
    return if (legs == state.legs) state else state.copy(legs = legs)
}


internal fun DutyLeg.toLegFormState(): LegFormState {
    val vehicle = if (!isPassenger && (!vehicleSeries.isNullOrBlank() || !vehicleNumber.isNullOrBlank())) displayVehicle else ""
    return LegFormState(
        startStation = startStation,
        endStation = endStation,
        trainNumber = if (isPassenger) "" else trainNumber,
        vehicle = vehicle,
        distanceKm = if (isPassenger) "" else distanceKm?.toString()?.replace('.', ',') ?: "",
        isPassenger = isPassenger
    )
}
