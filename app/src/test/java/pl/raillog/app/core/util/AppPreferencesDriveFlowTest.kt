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
}
