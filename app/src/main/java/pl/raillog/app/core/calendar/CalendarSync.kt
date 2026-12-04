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
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.domain.model.Duty

data class WritableCalendar(val id: Long, val displayName: String, val accountName: String)
data class CalendarAddResult(val added: Int, val alreadyPresent: Int, val failed: Int) {
    val success: Boolean get() = failed == 0
}
data class CalendarClearResult(
    val success: Boolean,
    val deletedCount: Int = 0
)

object CalendarSync {
    private val mutex = Mutex()
    private val eventColumns = arrayOf(
        CalendarContract.Events._ID,
        CalendarContract.Events.DESCRIPTION,
        CalendarContract.Events.UID_2445
    )

    private data class ActiveEvent(
        val id: Long,
        val description: String,
        val uid2445: String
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

    suspend fun addDuties(context: Context, calendarId: Long, duties: List<Duty>): CalendarAddResult = mutex.withLock {
        val unique = duties.distinctBy { it.id }
        if (!hasPermissions(context) || writableCalendars(context).none { it.id == calendarId }) {
            return@withLock CalendarAddResult(0, 0, unique.size)
        }
        try {
            val existing = queryActiveEvents(context, calendarId)
                ?: return@withLock CalendarAddResult(0, 0, unique.size)
            val known = existing.mapNotNull { event ->
                CalendarCleanupPolicy.dutySourceId(event.description, event.uid2445)
            }.toSet()
            val pending = unique.filter { it.id !in known }
            val already = unique.size - pending.size
            var inserted = 0
            pending.chunked(400).forEach { chunk ->
                val ops = chunk.map { duty ->
                    val event = CalendarEventMapper.fromDuty(duty)
                    val values = ContentValues().apply {
                        put(CalendarContract.Events.CALENDAR_ID, calendarId)
                        put(CalendarContract.Events.TITLE, event.title)
                        put(CalendarContract.Events.DTSTART, event.startMillis)
                        put(CalendarContract.Events.DTEND, event.endMillis)
                        put(CalendarContract.Events.ALL_DAY, if (event.allDay) 1 else 0)
                        put(CalendarContract.Events.EVENT_TIMEZONE, event.timeZone)
                        put(CalendarContract.Events.DESCRIPTION, event.description)
                        put(CalendarContract.Events.UID_2445, event.uid2445)
                    }
                    ContentProviderOperation.newInsert(CalendarContract.Events.CONTENT_URI).withValues(values).build()
                }
                try {
                    val results = context.contentResolver.applyBatch(CalendarContract.AUTHORITY, ArrayList(ops))
                    inserted += results.count { it.uri != null }
                    if (results.any { it.uri == null }) {
                        return@withLock CalendarAddResult(inserted, already, pending.size - inserted)
                    }
                } catch (_: Exception) {
                    val persistedEvents = runCatching { queryActiveEvents(context, calendarId) }.getOrNull()
                        ?: return@withLock CalendarAddResult(inserted, already, pending.size - inserted)
                    val persisted = persistedEvents.mapNotNull {
                        CalendarCleanupPolicy.dutySourceId(it.description, it.uid2445)
                    }.toSet()
                    inserted = pending.count { it.id in persisted && it.id !in known }
                    return@withLock CalendarAddResult(inserted, already, pending.size - inserted)
                }
            }
            CalendarAddResult(inserted, already, 0)
        } catch (_: Exception) {
            CalendarAddResult(0, 0, unique.size)
        }
    }

    suspend fun removeRailLogEvents(context: Context): CalendarClearResult = mutex.withLock {
        if (!hasPermissions(context)) return@withLock CalendarClearResult(false)
        val prefs = AppPreferences(context)
        val calendarId = prefs.calendarId
        if (calendarId < 0 || writableCalendars(context).none { it.id == calendarId }) return@withLock CalendarClearResult(false)
        runCatching {
            val activeEvents = queryActiveEvents(context, calendarId)
                ?: return@runCatching CalendarClearResult(false)
            val ids = activeEvents.filter {
                CalendarCleanupPolicy.hasRailLogSource(it.description, it.uid2445)
            }.map(ActiveEvent::id)
            val deletion = deleteEventsById(context, calendarId, ids)
            if (!deletion.success) return@runCatching CalendarClearResult(false, deletedCount = deletion.deletedCount)
            CalendarClearResult(success = true, deletedCount = deletion.deletedCount)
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
                    add(
                        ActiveEvent(
                            id = cursor.getLong(0),
                            description = cursor.getString(1).orEmpty(),
                            uid2445 = cursor.getString(2).orEmpty()
                        )
                    )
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
