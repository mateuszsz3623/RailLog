package pl.raillog.app.domain.distance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KmFormatTest {
    @Test fun parsesDecimalSeparatorsAndRejectsInvalidRangesOrPrecision() {
        assertEquals(312.5, KmFormat.parse("312,5")!!, 0.0)
        assertEquals(312.5, KmFormat.parse("312.5")!!, 0.0)
        listOf("abc", "0", "2000.1", "12.34", "-3").forEach { assertNull(KmFormat.parse(it)) }
    }

    @Test fun formatsDecimalAndGroupsThousands() {
        assertEquals("300 km", KmFormat.format(300.0))
        assertEquals("312,5 km", KmFormat.format(312.5))
        assertEquals("12 480 km", KmFormat.format(12480.0))
    }
}
