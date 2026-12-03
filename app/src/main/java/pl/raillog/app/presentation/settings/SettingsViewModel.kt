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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.raillog.app.core.util.IcsParser
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.core.drive.DriveBackupWorker
import pl.raillog.app.core.drive.DriveBackupPolicy
import pl.raillog.app.core.drive.DriveSession
import pl.raillog.app.core.drive.DriveFile
import pl.raillog.app.core.calendar.CalendarSync
import pl.raillog.app.core.calendar.WritableCalendar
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
    private val _calendarPlan = MutableStateFlow(appPreferences.calendarPlanEnabled)
    val calendarPlan: StateFlow<Boolean> = _calendarPlan.asStateFlow()
    private val _calendarDuties = MutableStateFlow(appPreferences.calendarDutiesEnabled)
    val calendarDuties: StateFlow<Boolean> = _calendarDuties.asStateFlow()
    private val _calendarRemoving = MutableStateFlow(false)
    val calendarRemoving: StateFlow<Boolean> = _calendarRemoving.asStateFlow()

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
    fun selectCalendar(id: Long) { appPreferences.calendarId = id; _calendarId.value = id; requestCalendarSync() }
    fun setCalendarPlan(enabled: Boolean) { appPreferences.calendarPlanEnabled = enabled; _calendarPlan.value = enabled; requestCalendarSync() }
    fun setCalendarDuties(enabled: Boolean) { appPreferences.calendarDutiesEnabled = enabled; _calendarDuties.value = enabled; requestCalendarSync() }
    fun removeCalendarEvents() { appContext?.let { context -> viewModelScope.launch {
        _calendarRemoving.value = true
        try {
            val result = withContext(Dispatchers.IO) { CalendarSync.removeRailLogEvents(context) }
            _calendarId.value = appPreferences.calendarId
            _calendarPlan.value = appPreferences.calendarPlanEnabled
            _calendarDuties.value = appPreferences.calendarDutiesEnabled
            val message = when {
                !result.success -> "Nie udało się usunąć wydarzeń (sprawdź uprawnienia)"
                result.syncDisabled -> "Wydarzenia usunięte, synchronizacja wyłączona"
                else -> "Wydarzenia usunięte ze starego kalendarza; ustawienia nowego pozostają bez zmian"
            }
            _events.emit(SettingsEvent.ShowMessage(message))
        } finally { _calendarRemoving.value = false }
    } } }
    private fun requestCalendarSync() { (appContext?.applicationContext as? pl.raillog.app.RailLogApplication)?.requestCalendarSync() }
    private fun scheduleDriveBackup() {
        appContext?.let { DriveBackupWorker.schedule(it, _driveInterval.value, _driveWifiOnly.value) }
    }
    private fun ensureDriveGeneration(generation: Long) {
        if (!appPreferences.driveConnected || appPreferences.driveSessionGeneration != generation) {
            throw IllegalStateException("Połączenie z Dyskiem Google uległo zmianie")
        }
    }

    val distanceEnabled = appPreferences.distanceEnabledFlow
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

    private val _backfillPreview = MutableStateFlow<BackfillResult?>(null)
    val backfillPreview: StateFlow<BackfillResult?> = _backfillPreview.asStateFlow()

    fun setDistanceEnabled(enabled: Boolean) { appPreferences.distanceEnabled = enabled }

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
    }

    fun importPlan(icsText: String) {
        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val events = withContext(Dispatchers.Default) { IcsParser.parse(icsText) }
                val summary = planRepository.importPlan(events)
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
                planRepository.clearPlan()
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
