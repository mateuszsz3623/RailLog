package pl.raillog.app.domain.distance

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RouteDistanceMemoryTest {
    @Test fun newestDutyDateThenUpdatedAtWinsAndReverseDirectionSharesKey() {
        val old = distanceDuty(LocalDate.of(2025, 1, 1), 900, distanceLeg("A", "B", 100.0))
        val newDate = distanceDuty(LocalDate.of(2025, 2, 1), 1, distanceLeg("B", "A", 120.0))
        val newestUpdate = distanceDuty(LocalDate.of(2025, 2, 1), 2, distanceLeg("A", "B", 125.5))
        assertEquals(mapOf(RouteKey.of("A", "B")!! to 125.5), RouteDistanceMemory.build(listOf(newestUpdate, old, newDate)))
    }

    @Test fun missingKmAndInvalidRouteAreIgnored() {
        val duty = distanceDuty(legs = *arrayOf(distanceLeg("A", "B"), distanceLeg("", "C", 10.0)))
        assertEquals(emptyMap<String, Double>(), RouteDistanceMemory.build(listOf(duty)))
    }
}
