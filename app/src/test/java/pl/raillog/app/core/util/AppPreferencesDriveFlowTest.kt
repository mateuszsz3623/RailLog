package pl.raillog.app.core.util

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppPreferencesDriveFlowTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun clearPreferences() {
        context.getSharedPreferences("raillog_app_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun resetPreferences() {
        context.getSharedPreferences("raillog_app_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun lastBackupFlowUpdatesAcrossInstancesAndWhenStateIsCleared() {
        val settingsPreferences = AppPreferences(context)
        val workerPreferences = AppPreferences(context)

        workerPreferences.recordDriveBackup(timestamp = 1234L, updatedAt = 1200L, dutyCount = 8)
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals(1234L, settingsPreferences.driveLastBackupAtFlow.value)

        workerPreferences.clearDriveBackupState()
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals(0L, settingsPreferences.driveLastBackupAtFlow.value)
    }

    @Test
    fun planLinkStateFlowObservesWorkerUpdatesFromAnotherPreferencesInstance() {
        val settingsPreferences = AppPreferences(context)
        val workerPreferences = AppPreferences(context)
        val generation = workerPreferences.beginPlanLinkChange()

        assertEquals(true, workerPreferences.savePlanLinkIfCurrent("https://calendar.example/private.ics", generation, 1234L))
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals("https://calendar.example/private.ics", settingsPreferences.planLinkSnapshotFlow.value.url)
        assertEquals(1234L, settingsPreferences.planLinkSnapshotFlow.value.lastRefreshAt)

        workerPreferences.recordPlanLinkRefreshIfCurrent("https://calendar.example/private.ics", generation, 5678L)
        shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals(5678L, settingsPreferences.planLinkSnapshotFlow.value.lastRefreshAt)
    }

    @Test
    fun distancePreferenceDefaultsToTrueAndPersistsBothValuesAcrossInstances() {
        val preferences = AppPreferences(context)
        assertEquals(true, preferences.distanceEnabled)
        assertEquals(true, preferences.distanceEnabledFlow.value)

        preferences.distanceEnabled = false
        val restoredFalse = AppPreferences(context)
        assertEquals(false, restoredFalse.distanceEnabled)
        assertEquals(false, restoredFalse.distanceEnabledFlow.value)

        restoredFalse.distanceEnabled = true
        val restoredTrue = AppPreferences(context)
        assertEquals(true, restoredTrue.distanceEnabled)
        assertEquals(true, restoredTrue.distanceEnabledFlow.value)
    }

    @Test
    fun widgetPreferenceFlowsObserveChangesFromAnotherInstance() {
        val widgetPreferences = AppPreferences(context)
        val settingsPreferences = AppPreferences(context)

        settingsPreferences.distanceEnabled = false
        settingsPreferences.kilometerAmountsEnabled = true
        settingsPreferences.kilometerRateGrosz = 90L
        settingsPreferences.setCustomWorkingTimeNormMinutes(java.time.YearMonth.of(2026, 6), 9_150)
        shadowOf(android.os.Looper.getMainLooper()).idle()

        assertEquals(false, widgetPreferences.distanceEnabledFlow.value)
        assertEquals(true, widgetPreferences.kilometerAmountsEnabledFlow.value)
        assertEquals(90L, widgetPreferences.kilometerRateGroszFlow.value)
        assertEquals(9_150, widgetPreferences.workingTimeNormOverridesFlow.value[java.time.YearMonth.of(2026, 6)])
    }

    @Test
    fun customNormsPersistByMonthAndYearAndCanRestoreOneMonthIndependently() {
        val firstMonth = java.time.YearMonth.of(2026, 6)
        val nextYear = java.time.YearMonth.of(2027, 6)
        val preferences = AppPreferences(context)
        preferences.setCustomWorkingTimeNormMinutes(firstMonth, 9_150)
        preferences.setCustomWorkingTimeNormMinutes(nextYear, 0)

        val restored = AppPreferences(context)
        assertEquals(9_150, restored.workingTimeNormMinutes(firstMonth))
        assertEquals(0, restored.workingTimeNormMinutes(nextYear))
        assertEquals(WorkingTimeNorm.normHours(firstMonth.plusMonths(1)) * 60, restored.workingTimeNormMinutes(firstMonth.plusMonths(1)))

        restored.restoreDefaultWorkingTimeNorm(firstMonth)
        val afterRestore = AppPreferences(context)
        assertEquals(WorkingTimeNorm.normHours(firstMonth) * 60, afterRestore.workingTimeNormMinutes(firstMonth))
        assertEquals(0, afterRestore.workingTimeNormMinutes(nextYear))
    }
}
