package pl.raillog.app.domain.plan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PlanUrlTest {
    @Test
    fun normalizesWebcalSchemeToHttps() {
        assertEquals("https://calendar.example/plan.ics?key=private", PlanUrl.normalizeAndValidate(" webcal://calendar.example/plan.ics?key=private "))
        assertEquals("https://calendar.example/plan.ics", PlanUrl.normalizeAndValidate("https://calendar.example/plan.ics"))
    }

    @Test
    fun rejectsNonHttpsMalformedAndCredentialUrls() {
        listOf("http://calendar.example/a.ics", "ftp://calendar.example/a.ics", "https:///missing-host", "https://user:pass@calendar.example/a.ics")
            .forEach { url -> assertThrows(IllegalArgumentException::class.java) { PlanUrl.normalizeAndValidate(url) } }
    }
}
