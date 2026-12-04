package pl.raillog.app.domain.distance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DistanceBackfillTest {
    @Test fun fillsNullOnlyBothDirectionsAndIgnoresUnknownRoutes() {
        val existing = distanceDuty(legs = *arrayOf(distanceLeg("A", "B", 55.0)))
        val candidate = distanceDuty(legs = *arrayOf(distanceLeg("B", "A"), distanceLeg("C", "D")))
        val result = DistanceBackfill.plan(listOf(existing, candidate), mapOf(RouteKey.of("A", "B")!! to 60.0))
        assertEquals(1, result.updatedDutyCount)
        assertEquals(1, result.updatedLegCount)
        assertEquals(55.0, existing.legs.first().distanceKm!!, 0.0)
        assertEquals(60.0, result.duties.single().legs[0].distanceKm!!, 0.0)
        assertNull(result.duties.single().legs[1].distanceKm)
    }
}
