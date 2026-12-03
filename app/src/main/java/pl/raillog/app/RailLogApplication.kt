package pl.raillog.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import pl.raillog.app.core.reminder.ReminderScheduler
import pl.raillog.app.core.database.RailLogDatabase
import pl.raillog.app.core.util.AutoBackupStore
import pl.raillog.app.core.drive.DriveBackupWorker
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.data.repository.DutyRepositoryImpl
import pl.raillog.app.data.repository.PlanRepositoryImpl
import pl.raillog.app.presentation.widget.RailLogWidget
import androidx.glance.appwidget.updateAll
import pl.raillog.app.domain.repository.DutyRepository
import pl.raillog.app.domain.repository.PlanRepository
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collect
import pl.raillog.app.core.calendar.CalendarSync
import pl.raillog.app.core.plan.PlanRefreshCoordinator
import pl.raillog.app.core.plan.PlanRefreshWorker

class RailLogApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun requestReminderRefresh() {
        applicationScope.launch { runCatching { pl.raillog.app.core.reminder.ReminderScheduler(this@RailLogApplication).refresh() } }
    }

    fun requestWidgetRefresh() {
        applicationScope.launch { runCatching { RailLogWidget().updateAll(this@RailLogApplication) } }
    }

    fun requestCalendarSync() {
        applicationScope.launch { runCatching { CalendarSync.synchronize(this@RailLogApplication) } }
    }


    companion object { const val REMINDER_CHANNEL_ID = "raillog_reminders" }

    lateinit var database: RailLogDatabase
        private set

    lateinit var dutyRepository: DutyRepository
        private set

    lateinit var planRepository: PlanRepository
        private set

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(REMINDER_CHANNEL_ID, "Przypomnienia", NotificationManager.IMPORTANCE_DEFAULT)
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel("drive_backups", "Kopie zapasowe", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        database = RailLogDatabase.getDatabase(this)
        dutyRepository = DutyRepositoryImpl(database.dutyDao(), AutoBackupStore(File(filesDir, "auto_backup")))
        planRepository = PlanRepositoryImpl(database.plannedDutyDao())
        applicationScope.launch {
            combine(dutyRepository.getAllDuties(), planRepository.getPlannedDuties()) { _, _ -> Unit }
                .collect { CalendarSync.synchronize(this@RailLogApplication) }
        }
        val preferences = AppPreferences(this)
        PlanRefreshCoordinator.recoverInterruptedCandidate(preferences)
        if (preferences.driveConnected && preferences.driveBackupIntervalDays > 0) {
            DriveBackupWorker.schedule(this, preferences.driveBackupIntervalDays, preferences.driveBackupWifiOnly)
        }
        val planLink = preferences.planLinkSnapshot()
        if (planLink.url.isNotBlank()) {
            PlanRefreshWorker.schedule(this)
            if (planLink.lastRefreshAt == 0L || System.currentTimeMillis() - planLink.lastRefreshAt > 6 * 60 * 60 * 1000L) {
                PlanRefreshWorker.runNow(this)
            }
        }
    }
}
