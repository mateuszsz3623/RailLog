package pl.raillog.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.raillog.app.presentation.settings.parseKilometerRateGrosz

class KilometerRateParserTest {
    @Test fun acceptsBothDecimalSeparators() {
        assertEquals(45L, parseKilometerRateGrosz("0,45"))
        assertEquals(45L, parseKilometerRateGrosz("0.45"))
    }
    @Test fun rejectsZeroNegativeExcessPrecisionAndMalformedValues() {
        listOf("0", "-1", "1,234", "abc", "1,2.3").forEach { assertNull(parseKilometerRateGrosz(it)) }
    }
}
