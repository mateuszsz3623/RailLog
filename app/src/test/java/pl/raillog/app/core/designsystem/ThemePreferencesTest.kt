package pl.raillog.app.core.designsystem

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ThemePreferencesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs get() = context.getSharedPreferences("raillog_theme_prefs", Context.MODE_PRIVATE)

    @Before
    fun clearPreferences() {
        prefs.edit().clear().commit()
    }

    @After
    fun resetPreferences() {
        prefs.edit().clear().commit()
    }

    @Test
    fun defaultsAndUnknownStoredValueUseSystemMode() {
        assertEquals(AppThemeMode.SYSTEM, ThemePreferences(context).themeMode.value)

        prefs.edit().putString("app_theme_mode", "UNRECOGNIZED").commit()
        assertEquals(AppThemeMode.SYSTEM, ThemePreferences(context).themeMode.value)
    }

    @Test
    fun savedModesAreRestoredByNewInstances() {
        AppThemeMode.entries.forEach { mode ->
            ThemePreferences(context).setThemeMode(mode)
            val restoredPreferences = ThemePreferences(context)
            assertEquals(mode, restoredPreferences.themeMode.value)
        }
    }
}
