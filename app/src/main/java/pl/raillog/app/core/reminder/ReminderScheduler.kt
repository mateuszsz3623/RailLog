package pl.raillog.app.core.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.flow.first
import pl.raillog.app.RailLogApplication
import pl.raillog.app.core.util.AppPreferences
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.TimeUnit

class ReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val workManager = WorkManager.getInstance(appContext)

    suspend fun refresh() {
        refreshMutex.withLock {
            val prefs = AppPreferences(appContext)
            if (!prefs.afterDutyReminderEnabled && !prefs.dailyReminderEnabled) {
                workManager.cancelUniqueWork(UNIQUE_WORK)
                return@withLock
            }
            val app = appContext as RailLogApplication
            val zone = ZoneId.systemDefault()
            val plans = app.planRepository.getPlannedDuties().first()
            val duties = app.dutyRepository.getAllDuties().first()
            val occurrence = ReminderTimeCalculator.next(
                now = Instant.now(), plannedDuties = plans, savedDutyDates = duties.map { it.date }.toSet(),
                afterDutyEnabled = prefs.afterDutyReminderEnabled, dailyEnabled = prefs.dailyReminderEnabled,
                dailyTime = runCatching { LocalTime.parse(prefs.dailyReminderTime, DateTimeFormatter.ofPattern("HH:mm")) }
                    .getOrDefault(LocalTime.of(21, 0)),
                zone = zone
            )
            if (occurrence == null) {
                workManager.cancelUniqueWork(UNIQUE_WORK)
                return@withLock
            }
            val delay = Duration.between(Instant.now(), occurrence.at).toMillis().coerceAtLeast(0)
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(
                    workDataOf(
                        ReminderWorker.KEY_PLANNED_ID to (occurrence.plannedDuty?.id ?: -1L),
                        ReminderWorker.KEY_OCCURRENCE_AT to occurrence.at.toEpochMilli()
                    )
                )
                .build()
            workManager.enqueueUniqueWork(UNIQUE_WORK, ExistingWorkPolicy.REPLACE, request)
        }
    }

    companion object { const val UNIQUE_WORK = "raillog_reminder"; private val refreshMutex = Mutex() }
}
