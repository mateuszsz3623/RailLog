package pl.raillog.app

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import pl.raillog.app.presentation.settings.createBackupShareIntent
import pl.raillog.app.presentation.settings.backupFileName
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupFileNameTest {
    @Test
    fun createsDatedJsonBackupFilename() {
        assertEquals("raillog-kopia-2026-03-07.json", backupFileName(LocalDate.of(2026, 3, 7)))
    }

    @Test
    fun shareIntentUsesFileProviderJsonUriAndReadGrant() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "backup/${backupFileName(LocalDate.of(2026, 3, 7))}")
        file.parentFile?.mkdirs()
        file.writeText("{}")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        val intent = createBackupShareIntent(uri)

        assertEquals("content", uri.scheme)
        assertEquals("application/json", intent.type)
        assertEquals(uri, intent.getParcelableExtra(Intent.EXTRA_STREAM))
        assertEquals(uri, intent.clipData?.getItemAt(0)?.uri)
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals("com.google.android.apps.docs", intent.`package`)
    }
}
