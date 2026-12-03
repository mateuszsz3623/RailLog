package pl.raillog.app.core.calendar

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.content.ContentUris
import android.content.ContentProviderOperation
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import pl.raillog.app.RailLogApplication
import pl.raillog.app.core.util.AppPreferences

data class WritableCalendar(val id: Long, val displayName: String, val accountName: String)
data class CalendarClearResult(
    val success: Boolean,
    val syncDisabled: Boolean = false,
    val deletedCount: Int = 0
)

object CalendarSync {
    private val mutex = Mutex()
    private val eventColumns = arrayOf(
        CalendarContract.Events._ID,
        CalendarContract.Events.DESCRIPTION,
        CalendarContract.Events.DTSTART,
        CalendarContract.Events.ALL_DAY
    )

    private data class ActiveEvent(
        val id: Long,
        val description: String,
        val startMillis: Long,
        val allDay: Boolean
    )

    private data class DeleteResult(val success: Boolean, val deletedCount: Int)

    fun hasPermissions(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun writableCalendars(context: Context): List<WritableCalendar> {
        if (!hasPermissions(context)) return emptyList()
        return runCatching {
            context.contentResolver.query(CalendarContract.Calendars.CONTENT_URI,
                arrayOf(CalendarContract.Calendars._ID, CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                    CalendarContract.Calendars.ACCOUNT_NAME), "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?",
                arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString()), null)?.use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(WritableCalendar(cursor.getLong(0), cursor.getString(1).orEmpty(), cursor.getString(2).orEmpty()))
                }
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    suspend fun synchronize(context: Context): Boolean = mutex.withLock {
        if (!hasPermissions(context)) return@withLock false
        val app = context.applicationContext as? RailLogApplication ?: return@withLock false
        val prefs = AppPreferences(context)
        val settings = prefs.calendarSyncSettings()
        val calendarId = settings.calendarId
        if (calendarId < 0 || writableCalendars(context).none { it.id == calendarId }) return@withLock false
        runCatching {
            val planned = app.planRepository.getPlannedDuties().first()
            val today = LocalDate.now(ZoneId.of("Europe/Warsaw"))
            val insertEndDay = maxOf(today, planned.maxOfOrNull { it.date } ?: today)
            val fromDay = today.minusDays(60)
            val duties = app.dutyRepository.getAllDuties().first()
            val events = buildList {
                if (settings.planEnabled) addAll(planned.filter { it.date in fromDay..insertEndDay }.map(CalendarEventMapper::fromPlan))
                if (settings.dutiesEnabled) addAll(duties.filter { it.date in fromDay..insertEndDay }.map(CalendarEventMapper::fromDuty))
            }
            val activeEvents = queryActiveEvents(context, calendarId) ?: return@runCatching false
            val staleIds = activeEvents.filter {
                CalendarCleanupPolicy.shouldDelete(it.description, it.startMillis, it.allDay, fromDay)
            }.map(ActiveEvent::id)
            val operations = ArrayList<ContentProviderOperation>()
            staleIds.forEach { id ->
                operations += ContentProviderOperation.newDelete(
                    ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id)
                ).withExpectedCount(1).build()
            }
            events.forEach { event ->
                val values = ContentValues().apply {
                    put(CalendarContract.Events.CALENDAR_ID, calendarId)
                    put(CalendarContract.Events.TITLE, event.title)
                    put(CalendarContract.Events.DTSTART, event.startMillis)
                    put(CalendarContract.Events.DTEND, event.endMillis)
                    put(CalendarContract.Events.ALL_DAY, if (event.allDay) 1 else 0)
                    put(CalendarContract.Events.EVENT_TIMEZONE, event.timeZone)
                    put(CalendarContract.Events.DESCRIPTION, event.description)
                }
                operations += ContentProviderOperation.newInsert(CalendarContract.Events.CONTENT_URI)
                    .withValues(values).build()
            }
            val batchResults = operations.chunked(400).flatMap {
                context.contentResolver.applyBatch(CalendarContract.AUTHORITY, ArrayList(it)).toList()
            }
            if (batchResults.take(staleIds.size).any { it.count != 1 }) return@runCatching false
            val remainingIds = queryActiveEvents(context, calendarId)?.mapTo(mutableSetOf(), ActiveEvent::id)
                ?: return@runCatching false
            staleIds.none(remainingIds::contains)
        }.getOrDefault(false)
    }

    suspend fun removeRailLogEvents(context: Context): CalendarClearResult = mutex.withLock {
        if (!hasPermissions(context)) return@withLock CalendarClearResult(false)
        val prefs = AppPreferences(context)
        val calendarId = prefs.calendarSyncSettings().calendarId
        if (calendarId < 0 || writableCalendars(context).none { it.id == calendarId }) return@withLock CalendarClearResult(false)
        runCatching {
            val activeEvents = queryActiveEvents(context, calendarId)
                ?: return@runCatching CalendarClearResult(false)
            val ids = activeEvents.filter { CalendarCleanupPolicy.hasRailLogSource(it.description) }.map(ActiveEvent::id)
            val deletion = deleteEventsById(context, calendarId, ids)
            if (!deletion.success) return@runCatching CalendarClearResult(false, deletedCount = deletion.deletedCount)
            CalendarClearResult(
                success = true,
                syncDisabled = prefs.disableCalendarSyncIfSelected(calendarId),
                deletedCount = deletion.deletedCount
            )
        }.getOrDefault(CalendarClearResult(false))
    }

    private fun queryActiveEvents(context: Context, calendarId: Long): List<ActiveEvent>? =
        context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            eventColumns,
            "${CalendarContract.Events.CALENDAR_ID} = ? AND ${CalendarContract.Events.DELETED} = 0",
            arrayOf(calendarId.toString()),
            null
        )?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(ActiveEvent(cursor.getLong(0), cursor.getString(1).orEmpty(), cursor.getLong(2), cursor.getInt(3) != 0))
                }
            }
        }

    private fun deleteEventsById(context: Context, calendarId: Long, ids: List<Long>): DeleteResult {
        if (ids.isEmpty()) return DeleteResult(success = true, deletedCount = 0)
        val counts = ids.map { id ->
            context.contentResolver.delete(
                ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id),
                null,
                null
            )
        }
        val activeIds = queryActiveEvents(context, calendarId)?.mapTo(mutableSetOf(), ActiveEvent::id)
            ?: return DeleteResult(success = false, deletedCount = counts.count { it == 1 })
        val confirmedGoneCount = ids.count { it !in activeIds }
        val reportedCount = if (confirmedGoneCount == ids.size) confirmedGoneCount
            else minOf(confirmedGoneCount, counts.count { it == 1 })
        return DeleteResult(
            success = confirmedGoneCount == ids.size,
            deletedCount = reportedCount
        )
    }
}
