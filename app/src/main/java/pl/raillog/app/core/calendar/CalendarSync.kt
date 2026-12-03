package pl.raillog.app.core.calendar

import android.Manifest
import android.content.ContentProviderOperation
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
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
data class CalendarClearResult(val success: Boolean, val syncDisabled: Boolean = false)

object CalendarSync {
    private val mutex = Mutex()
    private val eventColumns = arrayOf(CalendarContract.Events._ID, CalendarContract.Events.DESCRIPTION,
        CalendarContract.Events.DTSTART, CalendarContract.Events.ALL_DAY)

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
            val operations = ArrayList<ContentProviderOperation>()
            val cursor = context.contentResolver.query(CalendarContract.Events.CONTENT_URI, eventColumns,
                "${CalendarContract.Events.CALENDAR_ID} = ?", arrayOf(calendarId.toString()), null)
            if (cursor == null) return@runCatching false
            cursor.use {
                while (it.moveToNext()) {
                    val description = it.getString(1).orEmpty()
                    val startMillis = it.getLong(2)
                    val allDay = it.getInt(3) != 0
                    if (CalendarCleanupPolicy.shouldDelete(description, startMillis, allDay, fromDay)) {
                        operations += ContentProviderOperation.newDelete(CalendarContract.Events.CONTENT_URI)
                            .withSelection("${CalendarContract.Events._ID} = ?", arrayOf(it.getLong(0).toString())).build()
                    }
                }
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
                operations += ContentProviderOperation.newInsert(CalendarContract.Events.CONTENT_URI).withValues(values).build()
            }
            operations.chunked(400).forEach { context.contentResolver.applyBatch(CalendarContract.AUTHORITY, ArrayList(it)) }
            true
        }.getOrDefault(false)
    }

    suspend fun removeRailLogEvents(context: Context): CalendarClearResult = mutex.withLock {
        if (!hasPermissions(context)) return@withLock CalendarClearResult(false)
        val prefs = AppPreferences(context)
        val calendarId = prefs.calendarSyncSettings().calendarId
        if (calendarId < 0 || writableCalendars(context).none { it.id == calendarId }) return@withLock CalendarClearResult(false)
        runCatching {
            val ops = ArrayList<ContentProviderOperation>()
            val cursor = context.contentResolver.query(CalendarContract.Events.CONTENT_URI, eventColumns,
                "${CalendarContract.Events.CALENDAR_ID} = ?", arrayOf(calendarId.toString()), null)
            if (cursor == null) return@runCatching CalendarClearResult(false)
            cursor.use {
                while (cursor.moveToNext()) {
                    if (CalendarCleanupPolicy.hasRailLogSource(cursor.getString(1).orEmpty())) {
                    ops += ContentProviderOperation.newDelete(CalendarContract.Events.CONTENT_URI)
                        .withSelection("${CalendarContract.Events._ID} = ?", arrayOf(cursor.getLong(0).toString())).build()
                    }
                }
            }
            ops.chunked(400).forEach { context.contentResolver.applyBatch(CalendarContract.AUTHORITY, ArrayList(it)) }
            CalendarClearResult(success = true, syncDisabled = prefs.disableCalendarSyncIfSelected(calendarId))
        }.getOrDefault(CalendarClearResult(false))
    }
}
