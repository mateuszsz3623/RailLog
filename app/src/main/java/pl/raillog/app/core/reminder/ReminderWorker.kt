package pl.raillog.app.core.reminder

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CancellationException
import pl.raillog.app.MainActivity
import pl.raillog.app.R
import pl.raillog.app.RailLogApplication
import pl.raillog.app.core.util.AppPreferences
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as RailLogApplication
        val prefs = AppPreferences(applicationContext)
        val id = inputData.getLong(KEY_PLANNED_ID, -1L)
        val expectedAt = inputData.getLong(KEY_OCCURRENCE_AT, -1L)
        try {
            if (id >= 0 && prefs.afterDutyReminderEnabled) {
                val plan = app.planRepository.getPlannedById(id)
                if (plan != null && plan.endAt + 15 * 60_000L == expectedAt) {
                    val savedDates = app.dutyRepository.getAllDuties().first().map { it.date }.toSet()
                    if (plan.date !in savedDates) postOnce(plan.displayName.removePrefix("Służba "), plan.id, "$id:$expectedAt", prefs)
                }
            } else if (id < 0 && prefs.dailyReminderEnabled) {
                val zone = ZoneId.systemDefault()
                val scheduled = Instant.ofEpochMilli(expectedAt).atZone(zone)
                val configured = runCatching { LocalTime.parse(prefs.dailyReminderTime, DateTimeFormatter.ofPattern("HH:mm")) }.getOrDefault(LocalTime.of(21, 0))
                val expectedForDate = scheduled.toLocalDate().atTime(configured).atZone(zone).toInstant().toEpochMilli()
                if (expectedForDate == expectedAt) postOnce("Twoje codzienne przypomnienie", null, "daily:$expectedAt", prefs)
            }
            ReminderScheduler(applicationContext).refresh()
            return Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return Result.retry()
        }
    }

    private fun postOnce(title: String, plannedId: Long?, key: String, prefs: AppPreferences) {
        if (prefs.wasReminderDelivered(key)) return
        if (post(title, plannedId)) prefs.markReminderDelivered(key)
    }

    private fun post(title: String, plannedId: Long?): Boolean {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            applicationContext.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return false
        val uri = if (plannedId != null) "raillog://new?plannedId=$plannedId" else "raillog://new"
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = android.net.Uri.parse(uri)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(applicationContext, plannedId?.toInt() ?: 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(applicationContext, RailLogApplication.REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(if (plannedId != null) "Zapisz służbę $title" else title)
            .setContentText("Dotknij, aby otworzyć formularz służby")
            .setContentIntent(pending).setAutoCancel(true).build()
        NotificationManagerCompat.from(applicationContext).notify((plannedId ?: DAILY_NOTIFICATION_ID).toInt(), notification)
        return true
    }

    companion object {
        const val KEY_PLANNED_ID = "planned_id"
        const val KEY_OCCURRENCE_AT = "occurrence_at"
        private const val DAILY_NOTIFICATION_ID = 972401
    }
}
