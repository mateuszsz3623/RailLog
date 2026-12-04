package pl.raillog.app.domain.distance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RouteKeyTest {
    @Test fun normalizesPolishWhitespaceAndDirection() {
        assertEquals(RouteKey.of("  Łódź   Fabryczna ", "Gdańsk"), RouteKey.of("gdansk", "lodz fabryczna"))
        assertNull(RouteKey.of("   ", "Gdańsk"))
    }

    @Test fun stationSeparatorsCannotMakeCollidingPairs() {
        assertNotEquals(RouteKey.of("A|B", "C"), RouteKey.of("A", "B|C"))
    }
}
