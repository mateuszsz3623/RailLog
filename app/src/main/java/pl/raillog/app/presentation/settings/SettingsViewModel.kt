package pl.raillog.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.core.drive.DriveBackupWorker
import pl.raillog.app.core.drive.DriveBackupPolicy
import pl.raillog.app.core.drive.DriveSession
import pl.raillog.app.core.drive.DriveFile
import pl.raillog.app.core.calendar.CalendarSync
import pl.raillog.app.core.calendar.CalendarDutySelection
import pl.raillog.app.core.calendar.WritableCalendar
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.core.plan.PlanRefreshCoordinator
import pl.raillog.app.core.plan.PlanRefreshOutcome
import pl.raillog.app.core.plan.PlanRefreshWorker
import pl.raillog.app.domain.plan.PlanUrl
import pl.raillog.app.domain.plan.PlanDownloadException
import pl.raillog.app.domain.plan.PlanHttpException
import pl.raillog.app.domain.plan.PlanContentException
import pl.raillog.app.domain.plan.InvalidPlanCalendarException
import android.content.Context
import pl.raillog.app.domain.distance.BackfillResult
import pl.raillog.app.domain.repository.AutoBackupInfo
import pl.raillog.app.domain.repository.DutyRepository
import pl.raillog.app.domain.repository.PlanRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter

sealed class SettingsEvent {
    data class ShareContent(val content: String, val mimeType: String, val filename: String) : SettingsEvent()
    data class ShareBackupToDrive(val content: String, val filename: String) : SettingsEvent()
    data class SaveToFile(val content: String, val filename: String) : SettingsEvent()
    data class ShowMessage(val message: String) : SettingsEvent()
    data class ShowSnackbar(val message: String) : SettingsEvent()
    data class RestoreBackupContent(val json: String) : SettingsEvent()
}

data class PlanInfo(val count: Int, val from: LocalDate, val to: LocalDate)

class SettingsViewModel(
    private val repository: DutyRepository,
    private val planRepository: PlanRepository,
    private val appPreferences: AppPreferences,
    private val appContext: Context? = null,
    private val requestReminderRefresh: () -> Unit = {},
    private val requestWidgetRefresh: () -> Unit = {}
) : ViewModel() {

    private val _driveConnected = MutableStateFlow(appPreferences.driveConnected)
    val driveConnected: StateFlow<Boolean> = _driveConnected.asStateFlow()
    private val _driveInterval = MutableStateFlow(appPreferences.driveBackupIntervalDays)
    val driveInterval: StateFlow<Int> = _driveInterval.asStateFlow()
    private val _driveWifiOnly = MutableStateFlow(appPreferences.driveBackupWifiOnly)
    val driveWifiOnly: StateFlow<Boolean> = _driveWifiOnly.asStateFlow()
    val driveLastBackup: StateFlow<Long> = appPreferences.driveLastBackupAtFlow
    private val _driveFiles = MutableStateFlow<List<DriveFile>>(emptyList())
    val driveFiles: StateFlow<List<DriveFile>> = _driveFiles.asStateFlow()
    private val _driveFilesLoading = MutableStateFlow(false)
    val driveFilesLoading: StateFlow<Boolean> = _driveFilesLoading.asStateFlow()
    private val _calendars = MutableStateFlow<List<WritableCalendar>>(emptyList())
    val calendars: StateFlow<List<WritableCalendar>> = _calendars.asStateFlow()
    private val _calendarId = MutableStateFlow(appPreferences.calendarId)
    val calendarId: StateFlow<Long> = _calendarId.asStateFlow()
    private val _calendarDutiesList = MutableStateFlow<List<Duty>>(emptyList())
    val calendarDutiesList: StateFlow<List<Duty>> = _calendarDutiesList.asStateFlow()
    private val _allDuties = MutableStateFlow<List<Duty>>(emptyList())
    private val _calendarAdding = MutableStateFlow(false)
    val calendarAdding: StateFlow<Boolean> = _calendarAdding.asStateFlow()
    private val _calendarFrom = MutableStateFlow(LocalDate.now())
    val calendarFrom: StateFlow<LocalDate> = _calendarFrom.asStateFlow()
    private val _calendarTo = MutableStateFlow(LocalDate.now())
    val calendarTo: StateFlow<LocalDate> = _calendarTo.asStateFlow()
    private val _calendarRangeError = MutableStateFlow<String?>(null)
    val calendarRangeError: StateFlow<String?> = _calendarRangeError.asStateFlow()
    private val _calendarSelected = MutableStateFlow<Set<Long>>(emptySet())
    val calendarSelected: StateFlow<Set<Long>> = _calendarSelected.asStateFlow()
    private val _calendarRemoving = MutableStateFlow(false)
    val calendarRemoving: StateFlow<Boolean> = _calendarRemoving.asStateFlow()
    private val _planLinkInput = MutableStateFlow(appPreferences.planLinkSnapshot().url)
    val planLinkInput: StateFlow<String> = _planLinkInput.asStateFlow()
    val planLinkState: StateFlow<AppPreferences.PlanLinkSnapshot> = appPreferences.planLinkSnapshotFlow
    private val _planLinkLoading = MutableStateFlow(false)
    val planLinkLoading: StateFlow<Boolean> = _planLinkLoading.asStateFlow()
    private var planRefreshJob: Job? = null

    fun setDriveConnected(connected: Boolean) {
        if (connected) appContext?.let { DriveBackupWorker.connect(it, appPreferences) } ?: run { appPreferences.driveConnected = true }
        else appContext?.let { DriveBackupWorker.disconnect(it, appPreferences) } ?: run { appPreferences.clearDriveBackupState() }
        _driveConnected.value = connected
        scheduleDriveBackup()
    }
    fun setDriveInterval(days: Int) {
        if (!_driveConnected.value) return
        appPreferences.driveBackupIntervalDays = days
        appPreferences.driveBackupEnabled = days > 0
        _driveInterval.value = days
        scheduleDriveBackup()
    }
    fun setDriveWifiOnly(enabled: Boolean) {
        if (!_driveConnected.value) return
        appPreferences.driveBackupWifiOnly = enabled
        _driveWifiOnly.value = enabled
        scheduleDriveBackup()
    }
    fun runDriveBackupNow() {
        appContext?.let(DriveBackupWorker::runNow)
    }
    fun loadDriveBackups() {
        viewModelScope.launch {
            _driveFilesLoading.value = true
            try {
                val context = appContext ?: return@launch
                val generation = appPreferences.driveSessionGeneration
                val drive = DriveSession(context, beforeRequest = { ensureDriveGeneration(generation) }).client()
                val files = withContext(Dispatchers.IO) { drive.list().filter { DriveBackupPolicy.isRailLogBackup(it) } }
                ensureDriveGeneration(generation)
                _driveFiles.value = files
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { _events.emit(SettingsEvent.ShowMessage("Nie udało się pobrać kopii z Dysku Google.")) }
            finally { _driveFilesLoading.value = false }
        }
    }
    fun restoreDriveBackup(file: DriveFile) {
        viewModelScope.launch {
            try {
                val context = appContext ?: return@launch
                val generation = appPreferences.driveSessionGeneration
                val drive = DriveSession(context, beforeRequest = { ensureDriveGeneration(generation) }).client()
                val json = withContext(Dispatchers.IO) { drive.download(file.id) }
                ensureDriveGeneration(generation)
                _events.emit(SettingsEvent.RestoreBackupContent(json))
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { _events.emit(SettingsEvent.ShowMessage("Nie udało się pobrać kopii z Dysku Google.")) }
        }
    }
    fun disconnectDrive() {
        appContext?.let { DriveBackupWorker.disconnect(it, appPreferences) } ?: run { appPreferences.clearDriveBackupState() }
        _driveConnected.value = false
        _driveInterval.value = 0
        appContext?.let { context -> viewModelScope.launch {
            try { withContext(Dispatchers.IO) { DriveSession(context).revoke() } }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { _events.emit(SettingsEvent.ShowMessage("Odłączono kopie lokalnie, ale nie udało się cofnąć zgody Google.")) }
        } }
    }

    fun loadCalendars() { appContext?.let { context -> viewModelScope.launch {
        _calendars.value = withContext(Dispatchers.IO) { CalendarSync.writableCalendars(context) }
    } } }
    fun selectCalendar(id: Long) {
        if (_calendarAdding.value || _calendarRemoving.value) return
        appPreferences.calendarId = id
        _calendarId.value = id
    }

    fun setCalendarRange(from: LocalDate, to: LocalDate) {
        if (from > to) {
            _calendarRangeError.value = "Data początkowa nie może być późniejsza niż końcowa."
            return
        }
        _calendarRangeError.value = null
        _calendarFrom.value = from
        _calendarTo.value = to
        refreshCalendarDutySelection()
    }

    private fun refreshCalendarDutySelection() {
        val filtered = CalendarDutySelection.inRange(_allDuties.value, _calendarFrom.value, _calendarTo.value)
        _calendarDutiesList.value = filtered
        _calendarSelected.value = _calendarSelected.value.intersect(filtered.map { it.id }.toSet())
    }

    fun toggleCalendarDuty(id: Long, checked: Boolean) {
        _calendarSelected.value = if (checked) _calendarSelected.value + id else _calendarSelected.value - id
    }

    fun selectAllCalendarDuties() {
        _calendarSelected.value = calendarDutiesList.value.map { it.id }.toSet()
    }
    fun addSelectedCalendarDuties() {
        val context = appContext ?: return
        viewModelScope.launch {
            val selected = CalendarDutySelection.selected(_calendarDutiesList.value, _calendarSelected.value)
            if (selected.isEmpty() || _calendarAdding.value || _calendarRemoving.value ||
                _calendarId.value < 0 || _calendarRangeError.value != null
            ) return@launch

            _calendarAdding.value = true
            try {
                val result = withContext(Dispatchers.IO) {
                    CalendarSync.addDuties(context, _calendarId.value, selected)
                }
                val message = if (result.success) {
                    "Dodano ${result.added}, pominięto ${result.alreadyPresent} już istniejących wydarzeń. " +
                        "Zapisano w kalendarzu Androida. Późniejsza synchronizacja Google zależy od dostawcy."
                } else {
                    "Dodano ${result.added}, już istniało ${result.alreadyPresent}, " +
                        "nie udało się dodać ${result.failed}. Możesz ponowić próbę."
                }
                _events.emit(SettingsEvent.ShowMessage(message))
            } finally {
                _calendarAdding.value = false
            }
        }
    }

    fun removeCalendarEvents() {
        val context = appContext ?: return
        viewModelScope.launch {
            if (_calendarAdding.value || _calendarRemoving.value) return@launch
            _calendarRemoving.value = true
            try {
                val result = withContext(Dispatchers.IO) {
                    CalendarSync.removeRailLogEvents(context)
                }
                val message = if (!result.success) {
                    "Nie udało się potwierdzić usunięcia wszystkich wydarzeń RailLog. Możesz ponowić próbę."
                } else {
                    "Usunięto ${result.deletedCount} wydarzeń RailLog z wybranego kalendarza."
                }
                _events.emit(SettingsEvent.ShowMessage(message))
            } finally {
                _calendarRemoving.value = false
            }
        }
    }
    private fun scheduleDriveBackup() {
        appContext?.let { DriveBackupWorker.schedule(it, _driveInterval.value, _driveWifiOnly.value) }
    }
    private fun ensureDriveGeneration(generation: Long) {
        if (!appPreferences.driveConnected || appPreferences.driveSessionGeneration != generation) {
            throw IllegalStateException("Połączenie z Dyskiem Google uległo zmianie")
        }
    }

    val distanceEnabled = appPreferences.distanceEnabledFlow
    val kilometerAmountsEnabled = appPreferences.kilometerAmountsEnabledFlow
    val kilometerRateGrosz = appPreferences.kilometerRateGroszFlow
    private val _afterDutyReminder = MutableStateFlow(appPreferences.afterDutyReminderEnabled)
    val afterDutyReminder: StateFlow<Boolean> = _afterDutyReminder.asStateFlow()
    private val _dailyReminder = MutableStateFlow(appPreferences.dailyReminderEnabled)
    val dailyReminder: StateFlow<Boolean> = _dailyReminder.asStateFlow()
    private val _dailyTime = MutableStateFlow(appPreferences.dailyReminderTime)
    val dailyTime: StateFlow<String> = _dailyTime.asStateFlow()

    fun setAfterDutyReminder(enabled: Boolean) {
        appPreferences.afterDutyReminderEnabled = enabled
        _afterDutyReminder.value = enabled
        refreshReminders()
    }
    fun setDailyReminder(enabled: Boolean) {
        appPreferences.dailyReminderEnabled = enabled
        _dailyReminder.value = enabled
        refreshReminders()
    }
    fun setDailyTime(value: String) {
        appPreferences.dailyReminderTime = value
        _dailyTime.value = value
        refreshReminders()
    }
    private fun refreshReminders() { requestReminderRefresh() }

    fun onPlanLinkInputChanged(value: String) { _planLinkInput.value = value }

    fun importPlanFromLink(rawUrl: String = _planLinkInput.value) {
        if (_planLinkLoading.value) return
        val normalized = try { PlanUrl.normalizeAndValidate(rawUrl) }
        catch (e: IllegalArgumentException) {
            viewModelScope.launch { _events.emit(SettingsEvent.ShowMessage(e.message ?: "Nieprawidłowy adres URL.")) }
            return
        }
        _planLinkInput.value = rawUrl
        _planLinkLoading.value = true
        planRefreshJob = viewModelScope.launch {
            var generation: Long? = null
            var succeeded = false
            try {
                val context = appContext ?: throw IllegalStateException("Nie można rozpocząć pobierania planu.")
                val reservedGeneration = PlanRefreshCoordinator.reserveCandidate(appPreferences)
                generation = reservedGeneration
                when (val outcome = PlanRefreshCoordinator.refreshCandidate(context, normalized, reservedGeneration, planRepository, appPreferences)) {
                    is PlanRefreshOutcome.Updated -> {
                        succeeded = true
                        _planLinkInput.value = outcome.url
                        PlanRefreshWorker.schedule(context)
                        _events.emit(SettingsEvent.ShowMessage("Wczytano ${outcome.summary.count} służb z linku"))
                    }
                    PlanRefreshOutcome.NoDuties -> _events.emit(SettingsEvent.ShowMessage("W pliku z linku nie znaleziono służb z godzinami"))
                    PlanRefreshOutcome.Stale, PlanRefreshOutcome.NoLink -> Unit
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _events.emit(SettingsEvent.ShowMessage(planRefreshError(error)))
            } finally {
                withContext(NonCancellable) {
                    val context = appContext
                    val gen = generation
                    if (!succeeded && gen != null) {
                        val cleared = PlanRefreshCoordinator.finishCandidate(appPreferences, gen)
                        if (cleared && context != null && appPreferences.planLinkSnapshot().url.isNotBlank()) {
                            PlanRefreshWorker.schedule(context)
                        }
                    }
                    _planLinkLoading.value = false
                    planRefreshJob = null
                }
            }
        }
    }

    fun refreshPlanLinkNow() {
        if (_planLinkLoading.value) return
        val context = appContext ?: return
        if (appPreferences.planLinkSnapshot().url.isBlank()) return
        _planLinkLoading.value = true
        planRefreshJob = viewModelScope.launch {
            try {
                when (val outcome = PlanRefreshCoordinator.refreshSavedLink(context, planRepository, appPreferences)) {
                    is PlanRefreshOutcome.Updated -> {
                        _events.emit(SettingsEvent.ShowMessage("Plan służb odświeżony"))
                    }
                    PlanRefreshOutcome.NoDuties -> _events.emit(SettingsEvent.ShowMessage("W pliku z linku nie znaleziono służb z godzinami"))
                    PlanRefreshOutcome.NoLink, PlanRefreshOutcome.Stale -> Unit
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _events.emit(SettingsEvent.ShowMessage(planRefreshError(error)))
            } finally {
                if (appPreferences.planLinkSnapshot().url.isNotBlank()) PlanRefreshWorker.schedule(context)
                _planLinkLoading.value = false
                planRefreshJob = null
            }
        }
    }

    fun disconnectPlanLink() {
        viewModelScope.launch {
            PlanRefreshCoordinator.disconnect(appContext, appPreferences)
            planRefreshJob?.cancel()
            _planLinkInput.value = ""
            _events.emit(SettingsEvent.ShowMessage("Odłączono link planu. Wczytany plan pozostaje w aplikacji."))
        }
    }

    private fun planRefreshError(error: Throwable): String = when (error) {
        is PlanHttpException -> "Serwer odpowiedział błędem HTTP ${error.statusCode}."
        is PlanContentException, is InvalidPlanCalendarException -> "To nie jest plik kalendarza (.ics)."
        is PlanDownloadException -> error.message ?: "Nie udało się pobrać planu."
        else -> "Nie udało się odświeżyć planu."
    }

    private val _backfillPreview = MutableStateFlow<BackfillResult?>(null)
    val backfillPreview: StateFlow<BackfillResult?> = _backfillPreview.asStateFlow()

    fun setDistanceEnabled(enabled: Boolean) { appPreferences.distanceEnabled = enabled; requestWidgetRefresh() }
    fun setKilometerAmountsEnabled(enabled: Boolean) { appPreferences.kilometerAmountsEnabled = enabled; requestWidgetRefresh() }
    fun setKilometerRateGrosz(value: Long) { appPreferences.kilometerRateGrosz = value; requestWidgetRefresh() }

    fun previewDistanceBackfill() {
        viewModelScope.launch {
            try {
                val preview = repository.previewDistanceBackfill()
                if (preview.updatedLegCount == 0) {
                    _events.emit(SettingsEvent.ShowSnackbar("Brak odcinków do uzupełnienia"))
                } else _backfillPreview.value = preview
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(SettingsEvent.ShowSnackbar("Błąd odczytu służb: ${e.localizedMessage}"))
            }
        }
    }

    fun dismissDistanceBackfillPreview() { _backfillPreview.value = null }

    fun confirmDistanceBackfill() {
        if (_isProcessing.value) return
        _isProcessing.value = true
        viewModelScope.launch {
            try {
                val result = repository.backfillDistances()
                val message = if (result.updatedLegCount == 0) "Brak odcinków do uzupełnienia"
                else "Uzupełniono ${result.updatedLegCount} odcinków"
                _events.emit(SettingsEvent.ShowSnackbar(message))
                _backfillPreview.value = null
                refreshAutoBackup()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(SettingsEvent.ShowSnackbar("Błąd uzupełniania km: ${e.localizedMessage}"))
            } finally {
                _isProcessing.value = false
            }
        }
    }

    private val _events = MutableSharedFlow<SettingsEvent>()
    val events: SharedFlow<SettingsEvent> = _events.asSharedFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _autoBackupInfo = MutableStateFlow<AutoBackupInfo?>(null)
    val autoBackupInfo: StateFlow<AutoBackupInfo?> = _autoBackupInfo.asStateFlow()

    val planInfo: StateFlow<PlanInfo?> = planRepository.getPlannedDuties()
        .map { list ->
            if (list.isEmpty()) null else PlanInfo(list.size, list.minOf { it.date }, list.maxOf { it.date })
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        refreshAutoBackup()
        if (appContext?.let(CalendarSync::hasPermissions) == true) loadCalendars()
        viewModelScope.launch {
            repository.getAllDuties().collect { duties ->
                _allDuties.value = duties
                refreshCalendarDutySelection()
            }
        }
    }

    fun importPlan(icsText: String) {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val summary = PlanRefreshCoordinator.importFile(icsText, planRepository, appPreferences)
                if (summary != null) requestWidgetRefresh()
                refreshReminders()
                val message = if (summary == null) {
                    "W pliku nie znaleziono służb z godzinami"
                } else {
                    val dayMonth = DateTimeFormatter.ofPattern("dd.MM")
                    val full = DateTimeFormatter.ofPattern("dd.MM.yyyy")
                    "Wczytano ${summary.count} służb (${summary.from.format(dayMonth)}–${summary.to.format(full)})"
                }
                _events.emit(SettingsEvent.ShowMessage(message))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(SettingsEvent.ShowMessage("Błąd wczytywania planu: ${e.localizedMessage}"))
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun clearPlan() {
        viewModelScope.launch {
            try {
                PlanRefreshCoordinator.clearPlan(planRepository, appPreferences)
                requestWidgetRefresh()
                refreshReminders()
                _events.emit(SettingsEvent.ShowMessage("Plan służb wyczyszczony"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(SettingsEvent.ShowMessage("Błąd czyszczenia planu: ${e.localizedMessage}"))
            }
        }
    }

    private fun refreshAutoBackup() {
        viewModelScope.launch {
            _autoBackupInfo.value = try {
                repository.latestAutoBackupInfo()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
        }
    }

    fun undoLastRestore() {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val result = repository.restoreLatestAutoBackup()
                if (result.isSuccess) {
                    requestWidgetRefresh()
                    val count = result.getOrNull()?.count ?: 0
                    _events.emit(SettingsEvent.ShowMessage("Przywrócono dane sprzed ostatniej zmiany – $count służb ✓"))
                } else {
                    _events.emit(SettingsEvent.ShowMessage("Błąd przywracania: ${result.exceptionOrNull()?.localizedMessage}"))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(SettingsEvent.ShowMessage("Błąd przywracania: ${e.localizedMessage}"))
            } finally {
                _isProcessing.value = false
                refreshAutoBackup()
            }
        }
    }

    fun exportCsv() {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val csv = repository.exportCsv()
                _events.emit(
                    SettingsEvent.ShareContent(
                        content = csv,
                        mimeType = "text/csv",
                        filename = "RailLog_Sluzby_${fileDate()}.csv"
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(SettingsEvent.ShowMessage("Błąd eksportu CSV: ${e.localizedMessage}"))
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun saveJsonToFile() {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val json = repository.exportBackupJson()
                _events.emit(SettingsEvent.SaveToFile(json, "RailLog_Backup_${fileDate()}.json"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(SettingsEvent.ShowMessage("Błąd eksportu JSON: ${e.localizedMessage}"))
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun shareBackupToDrive() {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val json = repository.exportBackupJson()
                _events.emit(SettingsEvent.ShareBackupToDrive(json, backupFileName(LocalDate.now())))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(SettingsEvent.ShowMessage("Błąd tworzenia kopii: ${e.localizedMessage}"))
            } finally {
                _isProcessing.value = false
            }
        }
    }

    private fun fileDate(): String =
        java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy_MM_dd"))

    fun exportJson() {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val json = repository.exportBackupJson()
                _events.emit(
                    SettingsEvent.ShareContent(
                        content = json,
                        mimeType = "application/json",
                        filename = "RailLog_Backup_${fileDate()}.json"
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(SettingsEvent.ShowMessage("Błąd eksportu JSON: ${e.localizedMessage}"))
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun restoreBackup(jsonContent: String, overwrite: Boolean) {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val result = repository.restoreBackupJson(jsonContent, overwrite)
                if (result.isSuccess) {
                    requestWidgetRefresh()
                    val outcome = result.getOrNull()
                    val count = outcome?.count ?: 0
                    val message = if (!overwrite) {
                        "Dodano $count, pominięto ${outcome?.skippedDuplicates ?: 0} duplikatów ✓"
                    } else if (outcome?.autoBackupCreated == true) {
                        "Przywrócono $count służb ✓. Poprzednie dane zapisano – możesz je przywrócić w Ustawieniach."
                    } else {
                        "Pomyślnie przywrócono $count służb ✓"
                    }
                    _events.emit(SettingsEvent.ShowMessage(message))
                } else {
                    _events.emit(SettingsEvent.ShowMessage("Błąd przywracania: ${result.exceptionOrNull()?.localizedMessage}"))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(SettingsEvent.ShowMessage("Błąd przywracania: ${e.localizedMessage}"))
            } finally {
                _isProcessing.value = false
                refreshAutoBackup()
            }
        }
    }

    class Factory(
        private val repository: DutyRepository,
        private val planRepository: PlanRepository,
        private val appPreferences: AppPreferences,
        private val appContext: Context? = null,
        private val requestReminderRefresh: () -> Unit = {},
        private val requestWidgetRefresh: () -> Unit = {}
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository, planRepository, appPreferences, appContext, requestReminderRefresh, requestWidgetRefresh) as T
        }
    }
}
