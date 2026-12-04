package pl.raillog.app.core.calendar

import android.Manifest
import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CalendarContract
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver
import pl.raillog.app.RailLogApplication
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.domain.model.Duty
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(application = RailLogApplication::class, sdk = [35])
class CalendarSyncProviderTest {
    private lateinit var app: RailLogApplication
    private lateinit var prefs: AppPreferences
    private lateinit var provider: FakeCalendarProvider

    @Before
    fun setUp() = runBlocking {
        app = ApplicationProvider.getApplicationContext()
        shadowOf(app).grantPermissions(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
        provider = FakeCalendarProvider()
        provider.attachInfo(app, ProviderInfo().apply { authority = CalendarContract.AUTHORITY })
        ShadowContentResolver.registerProviderInternal(CalendarContract.AUTHORITY, provider)
        provider.reset()
        prefs = AppPreferences(app)
        prefs.calendarId = -1
        app.database.dutyDao().deleteAllDuties()
        app.database.plannedDutyDao().clearAll()
    }

    @After
    fun tearDown() = runBlocking {
        prefs.calendarId = -1
        app.database.dutyDao().deleteAllDuties()
        app.database.plannedDutyDao().clearAll()
        provider.reset()
    }

    @Test
    fun addingIsOneShotDeduplicatesBySourceIdAndOnlyTouchesChosenCalendar() = runBlocking {
        val today = LocalDate.now(ZoneId.of("Europe/Warsaw"))
        provider.addCalendar(10)
        provider.addCalendar(20)
        val dutyId = app.dutyRepository.saveDuty(
            Duty(date = today.minusDays(100), startTime = "22:00", endTime = "02:00", dutyDurationMinutes = 240)
        )
        val otherCalendarId = provider.addEvent(
            20, "Other calendar", "", today, CalendarCleanupPolicy.uidForDuty(dutyId)
        )
        val duty = app.dutyRepository.getAllDuties().first().single()
        val first = CalendarSync.addDuties(app, 10, listOf(duty))
        assertEquals(1, first.added)
        assertEquals(0, first.alreadyPresent)
        val retry = CalendarSync.addDuties(app, 10, listOf(duty))
        assertTrue(retry.success)
        assertEquals(0, retry.added)
        assertEquals(1, retry.alreadyPresent)
        assertEquals(1, provider.activeEvents(10).count {
            it.uid2445 == CalendarCleanupPolicy.uidForDuty(dutyId)
        })
        assertTrue(provider.activeEvents(20).any { it.id == otherCalendarId })
        val inserted = provider.activeEvents(10).single()
        assertEquals("", inserted.description)
        assertEquals(CalendarCleanupPolicy.uidForDuty(dutyId), inserted.uid2445)
        assertEquals(0, inserted.allDay)
        assertTrue(inserted.endMillis > inserted.startMillis)
    }

    @Test
    fun legacyDescriptionStillDeduplicatesNewDutyAddition() = runBlocking {
        val today = LocalDate.now(ZoneId.of("Europe/Warsaw"))
        provider.addCalendar(10)
        val dutyId = app.dutyRepository.saveDuty(
            Duty(date = today, startTime = "07:00", endTime = "08:00")
        )
        provider.addEvent(10, "Old visible event", "#raillog\n#raillog-duty-$dutyId", today)
        val duty = app.dutyRepository.getAllDuties().first().single()

        val result = CalendarSync.addDuties(app, 10, listOf(duty))

        assertTrue(result.success)
        assertEquals(0, result.added)
        assertEquals(1, result.alreadyPresent)
        assertEquals(1, provider.activeEvents(10).size)
    }

    @Test
    fun cleanupDeletesNewAndLegacyRailLogEventsButProtectsForeignUidAndOtherCalendars() = runBlocking {
        val today = LocalDate.now(ZoneId.of("Europe/Warsaw"))
        provider.addCalendar(10)
        provider.addCalendar(20)
        val newEvent = provider.addEvent(
            10, "Plain title", "Pociągi: IC 11", today, CalendarCleanupPolicy.uidForDuty(101)
        )
        val oldEvent = provider.addEvent(10, "Old", "#raillog\n#raillog-duty-102", today)
        val foreignUid = provider.addEvent(10, "Foreign", "Pociągi: IC 12", today, "raillog-duty-103@other.example")
        val otherCalendarEvent = provider.addEvent(
            20, "Other calendar", "", today, CalendarCleanupPolicy.uidForDuty(104)
        )
        prefs.calendarId = 10

        val result = CalendarSync.removeRailLogEvents(app)

        assertTrue(result.success)
        assertEquals(2, result.deletedCount)
        assertTrue(provider.activeEvents(10).any { it.id == foreignUid })
        assertTrue(provider.activeEvents(20).any { it.id == otherCalendarEvent })
        assertFalse(provider.activeEvents(10).any { it.id == newEvent || it.id == oldEvent })
    }

    @Test
    fun preferencesMigrationClearsLegacyAutomaticCalendarSwitches() {
        val legacyPrefs = app.getSharedPreferences("raillog_app_prefs", Context.MODE_PRIVATE)
        legacyPrefs.edit()
            .putBoolean("calendar_plan_enabled", true)
            .putBoolean("calendar_duties_enabled", true)
            .commit()

        AppPreferences(app)

        assertFalse(legacyPrefs.contains("calendar_plan_enabled"))
        assertFalse(legacyPrefs.contains("calendar_duties_enabled"))
    }

    @Test
    fun partialBatchFailureReportsWrittenEventsAndRetryCompletesRemainingDuty() = runBlocking {
        provider.addCalendar(10)
        val duties = (1L..401L).map { id ->
            Duty(id = id, date = LocalDate.of(2026, 1, 1).plusDays(id), startTime = "08:00", endTime = "09:00")
        }
        provider.throwOnInsertAttempt = 401

        val partial = CalendarSync.addDuties(app, 10, duties)

        assertEquals(400, partial.added)
        assertEquals(0, partial.alreadyPresent)
        assertEquals(1, partial.failed)
        provider.throwOnInsertAttempt = null

        val retry = CalendarSync.addDuties(app, 10, duties)

        assertTrue(retry.success)
        assertEquals(1, retry.added)
        assertEquals(400, retry.alreadyPresent)
        assertEquals(401, provider.activeEvents(10).size)
    }

    @Test
    fun settingsRemovalDeletesOnlyMarkedActiveEventsFromSelectedCalendarAndCountsThem() = runBlocking {
        val today = LocalDate.now(ZoneId.of("Europe/Warsaw"))
        provider.addCalendar(10)
        provider.addCalendar(20)
        val firstRailLogId = provider.addEvent(10, "Any title", "#raillog\n#raillog-plan-4", today)
        val secondRailLogId = provider.addEvent(10, "Another title", "#raillog\n#raillog-duty-9", today.minusDays(1))
        val unmarkedId = provider.addEvent(10, "Own event", "#raillog", today)
        val otherCalendarId = provider.addEvent(20, "Other", "#raillog\n#raillog-duty-10", today)
        prefs.calendarId = 10
        app.getSharedPreferences("raillog_app_prefs", Context.MODE_PRIVATE).edit()
            .putBoolean("calendar_plan_enabled", true).commit()

        val result = CalendarSync.removeRailLogEvents(app)

        assertTrue(result.success)
        assertEquals(2, result.deletedCount)
        assertFalse(app.getSharedPreferences("raillog_app_prefs", Context.MODE_PRIVATE)
            .contains("calendar_plan_enabled"))
        assertEquals(setOf(unmarkedId), provider.activeEvents(10).map { it.id }.toSet())
        assertTrue(provider.activeEvents(20).any { it.id == otherCalendarId })
        assertTrue(provider.deletedUris.contains(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, firstRailLogId)))
        assertTrue(provider.deletedUris.contains(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, secondRailLogId)))
    }

    @Test
    fun failedDeleteDoesNotReportSuccessAndNoMatchIsReportedAsZero() = runBlocking {
        val today = LocalDate.now(ZoneId.of("Europe/Warsaw"))
        provider.addCalendar(10)
        val ownedId = provider.addEvent(10, "Owned", "#raillog\n#raillog-duty-12", today)
        prefs.calendarId = 10
        provider.ignoreDeletes = true

        val failed = CalendarSync.removeRailLogEvents(app)
        assertFalse(failed.success)
        assertEquals(0, failed.deletedCount)
        assertTrue(provider.activeEvents(10).any { it.id == ownedId })

        provider.ignoreDeletes = false
        provider.zeroCountButMarkDeleted = true
        provider.markDeleted = true
        val removed = CalendarSync.removeRailLogEvents(app)
        assertTrue(removed.success)
        assertEquals(1, removed.deletedCount)
        assertEquals(1, provider.zeroCountDeleteCalls)
        assertTrue(provider.activeEvents(10).isEmpty())

        provider.zeroCountButMarkDeleted = false
        val noMatch = CalendarSync.removeRailLogEvents(app)
        assertTrue(noMatch.success)
        assertEquals(0, noMatch.deletedCount)
    }

    private class FakeCalendarProvider : ContentProvider() {
        private data class CalendarRow(val id: Long, val displayName: String, val accountName: String, val access: Int)
        data class EventRow(
            val id: Long,
            val calendarId: Long,
            val title: String,
            val description: String,
            val startMillis: Long,
            val endMillis: Long,
            val allDay: Int,
            val timeZone: String,
            val uid2445: String,
            var deleted: Int = 0
        )

        private val calendars = mutableListOf<CalendarRow>()
        private val events = mutableListOf<EventRow>()
        val deletedUris = mutableListOf<Uri>()
        var ignoreDeletes = false
        var zeroCountButMarkDeleted = false
        var zeroCountDeleteCalls = 0
        var markDeleted = true
        var throwOnInsertAttempt: Int? = null
        private var insertAttempts = 0
        private var nextId = 1L

        fun reset() {
            calendars.clear()
            events.clear()
            deletedUris.clear()
            ignoreDeletes = false
            zeroCountButMarkDeleted = false
            zeroCountDeleteCalls = 0
            markDeleted = true
            throwOnInsertAttempt = null
            insertAttempts = 0
            nextId = 1L
        }

        fun addCalendar(id: Long) {
            calendars += CalendarRow(id, "Calendar $id", "account$id@example.test", CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR)
        }

        fun addEvent(calendarId: Long, title: String, description: String, date: LocalDate, uid2445: String = ""): Long {
            val id = nextId++
            val start = date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
            events += EventRow(id, calendarId, title, description, start, start + 3_600_000, 1, "UTC", uid2445)
            return id
        }

        fun activeEvents(calendarId: Long) = events.filter { it.calendarId == calendarId && it.deleted == 0 }

        override fun onCreate() = true

        override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
            val columns = projection ?: emptyArray()
            val cursor = MatrixCursor(columns)
            if (uri.pathSegments.firstOrNull() == "calendars") {
                calendars.filter { it.access >= (selectionArgs?.firstOrNull()?.toIntOrNull() ?: 0) }.forEach { row ->
                    cursor.addRow(columns.map { column -> when (column) {
                        CalendarContract.Calendars._ID -> row.id
                        CalendarContract.Calendars.CALENDAR_DISPLAY_NAME -> row.displayName
                        CalendarContract.Calendars.ACCOUNT_NAME -> row.accountName
                        else -> null
                    } })
                }
            } else if (uri.pathSegments.firstOrNull() == "events") {
                val calendarId = selectionArgs?.firstOrNull()?.toLongOrNull()
                events.filter { row ->
                    (calendarId == null || row.calendarId == calendarId) &&
                        (!selection.orEmpty().contains(CalendarContract.Events.DELETED) || row.deleted == 0)
                }.forEach { row ->
                    cursor.addRow(columns.map { column -> when (column) {
                        CalendarContract.Events._ID -> row.id
                        CalendarContract.Events.CALENDAR_ID -> row.calendarId
                        CalendarContract.Events.TITLE -> row.title
                        CalendarContract.Events.DESCRIPTION -> row.description
                        CalendarContract.Events.DTSTART -> row.startMillis
                        CalendarContract.Events.DTEND -> row.endMillis
                        CalendarContract.Events.ALL_DAY -> row.allDay
                        CalendarContract.Events.EVENT_TIMEZONE -> row.timeZone
                        CalendarContract.Events.DELETED -> row.deleted
                        CalendarContract.Events.UID_2445 -> row.uid2445
                        else -> null
                    } })
                }
            }
            return cursor
        }

        override fun insert(uri: Uri, values: ContentValues?): Uri? {
            if (uri.pathSegments.firstOrNull() != "events") return null
            insertAttempts += 1
            if (insertAttempts == throwOnInsertAttempt) throw IllegalStateException("Injected batch failure")
            val row = EventRow(
                id = nextId++,
                calendarId = values?.getAsLong(CalendarContract.Events.CALENDAR_ID) ?: return null,
                title = values.getAsString(CalendarContract.Events.TITLE).orEmpty(),
                description = values.getAsString(CalendarContract.Events.DESCRIPTION).orEmpty(),
                startMillis = values.getAsLong(CalendarContract.Events.DTSTART) ?: 0L,
                endMillis = values.getAsLong(CalendarContract.Events.DTEND) ?: 0L,
                allDay = values.getAsInteger(CalendarContract.Events.ALL_DAY) ?: 0,
                timeZone = values.getAsString(CalendarContract.Events.EVENT_TIMEZONE).orEmpty(),
                uid2445 = values.getAsString(CalendarContract.Events.UID_2445).orEmpty()
            )
            events += row
            return ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, row.id)
        }

        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
            deletedUris += uri
            if (ignoreDeletes) return 0
            val id = uri.lastPathSegment?.toLongOrNull() ?: return 0
            val row = events.firstOrNull { it.id == id && it.deleted == 0 } ?: return 0
            if (markDeleted) row.deleted = 1 else events.remove(row)
            if (zeroCountButMarkDeleted) {
                zeroCountDeleteCalls++
                return 0
            }
            return 1
        }

        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
        override fun getType(uri: Uri): String? = null
    }
}
