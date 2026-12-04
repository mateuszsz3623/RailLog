package pl.raillog.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RailLogDeepLinksTest {

    @Test
    fun acceptsOnlySupportedViewDeepLinks() {
        assertTrue(RailLogDeepLinks.isSupported(viewIntent("raillog://new")))
        assertTrue(RailLogDeepLinks.isSupported(viewIntent("raillog://calendar")))
        assertTrue(RailLogDeepLinks.isSupported(viewIntent("raillog://statistics")))
        assertFalse(RailLogDeepLinks.isSupported(Intent(Intent.ACTION_MAIN, Uri.parse("raillog://new"))))
        assertFalse(RailLogDeepLinks.isSupported(viewIntent("https://example.com")))
        assertFalse(RailLogDeepLinks.isSupported(viewIntent("raillog://unknown")))
    }

    @Test
    fun restoresOnlyAnUnconsumedPendingDeepLink() {
        val launchIntent = viewIntent("raillog://calendar")
        assertTrue(launchIntent.filterEquals(RailLogDeepLinks.readInitialIntent(null, launchIntent)))

        val pendingState = Bundle()
        RailLogDeepLinks.savePendingIntent(pendingState, launchIntent)
        assertTrue(launchIntent.filterEquals(RailLogDeepLinks.readInitialIntent(pendingState, Intent())))

        val consumedState = Bundle()
        RailLogDeepLinks.savePendingIntent(consumedState, null)
        assertNull(RailLogDeepLinks.readInitialIntent(consumedState, launchIntent))
    }

    private fun viewIntent(uri: String) = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
}
