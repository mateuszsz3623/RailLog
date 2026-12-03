package pl.raillog.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackMailTest {
    @Test fun buildsMailForEachCategoryWithDiagnostics() {
        val expected = mapOf(FeedbackType.SUGGESTION to "sugestia", FeedbackType.BUG to "błąd", FeedbackType.OTHER to "uwaga")
        expected.forEach { (type, subject) ->
            val mail = FeedbackMail.build(type, "3.0.0", 10, "15", 35, "Google Pixel 9")
            assertEquals(CONTACT_EMAIL, mail.to)
            assertEquals("RailLog 3.0.0 — $subject", mail.subject)
            assertTrue(mail.body.startsWith("\n\n---\nRailLog 3.0.0 (10)\nAndroid 15 (API 35)\nUrządzenie: Google Pixel 9"))
        }
    }
}
