package pl.raillog.app.core.drive

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.raillog.app.MainActivity
import pl.raillog.app.RailLogApplication
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.core.util.BackupManager
import java.io.IOException
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class DriveBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) { operationMutex.withLock {
        val app = applicationContext as RailLogApplication
        val prefs = AppPreferences(applicationContext)
        val manual = inputData.getBoolean("manual", false)
        if (!prefs.driveConnected || (!manual && (!prefs.driveBackupEnabled || prefs.driveBackupIntervalDays == 0))) return@withLock Result.success()
        val generation = inputData.getLong("session_generation", prefs.driveSessionGeneration)
        try {
            val duties = app.database.dutyDao().getAllDutiesSnapshot()
            val maxUpdated = duties.maxOfOrNull { it.updatedAt }
            val snapshotUnchanged = !DriveBackupPolicy.isBackupNeeded(maxUpdated, duties.size, prefs.driveLastDataUpdatedAt.takeIf { it > 0 }, prefs.driveLastDutyCount)
            val drive = DriveSession(applicationContext, ::showReconnectNotification) { ensureSession(prefs, generation) }.client()
            if (DriveBackupPolicy.shouldAttemptRetention(prefs.driveRetentionPending)) runRetention(drive, prefs, generation)
            val requestedAt = inputData.getLong("requested_at", 0L)
            val manualAlreadySatisfied = manual && DriveBackupPolicy.shouldSkipManualBackup(requestedAt, prefs.driveLastBackupAt, snapshotUnchanged)
            if (!DriveBackupPolicy.shouldUpload(manual, snapshotUnchanged, manualAlreadySatisfied)) return@withLock Result.success()
            ensureSession(prefs, generation)
            drive.upload(DriveBackupPolicy.fileName(LocalDateTime.now()), BackupManager.createBackupJson(duties))
            val saved = synchronized(stateLock) {
                if (!isCurrentSession(prefs, generation)) false else {
                    prefs.recordDriveBackup(System.currentTimeMillis(), maxUpdated ?: 0L, duties.size)
                    true
                }
            }
            if (!saved) return@withLock Result.success()
            runRetention(drive, prefs, generation)
            Result.success()
        } catch (e: CancellationException) { throw e
        } catch (_: StaleDriveSessionException) { Result.success() }
        catch (_: IOException) { Result.retry() } catch (_: Exception) { Result.retry() }
    } }

    private suspend fun runRetention(drive: DriveClient, prefs: AppPreferences, generation: Long) {
        if (!prefs.driveRetentionPending || !isCurrentSession(prefs, generation)) return
        var allDeleted = true
        try {
            val files = drive.list()
            for (file in DriveBackupPolicy.filesToDelete(files)) {
                ensureSession(prefs, generation)
                try { drive.delete(file.id) }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { allDeleted = false }
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { allDeleted = false }
        if (allDeleted) synchronized(stateLock) { prefs.clearDriveRetentionPending(generation) }
    }

    private fun ensureSession(prefs: AppPreferences, generation: Long) {
        if (!isCurrentSession(prefs, generation)) throw StaleDriveSessionException()
    }

    private fun isCurrentSession(prefs: AppPreferences, generation: Long): Boolean =
        prefs.driveConnected && prefs.driveSessionGeneration == generation

    private class StaleDriveSessionException : IOException("Sesja Dysku Google została odłączona")

    private fun showReconnectNotification() {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Kopie zapasowe", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val pending = PendingIntent.getActivity(applicationContext, 7301, Intent(applicationContext, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification: Notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(pl.raillog.app.R.drawable.ic_launcher_foreground)
            .setContentTitle("Połącz ponownie RailLog z Dyskiem Google")
            .setContentText("Otwórz ustawienia, aby wznowić kopie zapasowe.")
            .setContentIntent(pending).setAutoCancel(true).build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val UNIQUE_WORK_NAME = "drive_auto_backup"
        private const val CHANNEL_ID = "drive_backups"
        private const val NOTIFICATION_ID = 7301
        private val operationMutex = Mutex()

        fun schedule(context: Context, days: Int, wifiOnly: Boolean) {
            if (days <= 0) {
                runCatching { WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME) }
                return
            }
            val manager = WorkManager.getInstance(context)
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                .build()
            val generation = AppPreferences(context).driveSessionGeneration
            val request = PeriodicWorkRequestBuilder<DriveBackupWorker>(days.toLong(), TimeUnit.DAYS)
                .setConstraints(constraints).setInputData(workDataOf("session_generation" to generation)).build()
            manager.enqueueUniquePeriodicWork(UNIQUE_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
        }
        fun runNow(context: Context) {
            val requestedAt = System.currentTimeMillis()
            val generation = AppPreferences(context).driveSessionGeneration
            WorkManager.getInstance(context).enqueueUniqueWork(
                MANUAL_WORK_NAME, androidx.work.ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<DriveBackupWorker>().setInputData(workDataOf("manual" to true, "requested_at" to requestedAt, "session_generation" to generation)).build()
            )
        }
        fun connect(context: Context, prefs: AppPreferences): Long {
            val generation = synchronized(stateLock) { prefs.beginDriveSession() }
            if (prefs.driveBackupIntervalDays > 0) schedule(context, prefs.driveBackupIntervalDays, prefs.driveBackupWifiOnly)
            return generation
        }
        fun disconnect(context: Context, prefs: AppPreferences) {
            synchronized(stateLock) { prefs.clearDriveBackupState() }
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
            WorkManager.getInstance(context).cancelUniqueWork(MANUAL_WORK_NAME)
        }
        const val MANUAL_WORK_NAME = "drive_manual_backup"
        private val stateLock = Any()
    }
}
