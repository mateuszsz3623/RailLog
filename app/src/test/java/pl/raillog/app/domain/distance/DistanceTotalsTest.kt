package pl.raillog.app.domain.distance

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class DistanceTotalsTest {
    private val dec31 = distanceDuty(LocalDate.of(2025, 12, 31), legs = *arrayOf(distanceLeg("A", "B", 100.5), distanceLeg("B", "C")))
    private val jan1 = distanceDuty(LocalDate.of(2026, 1, 1), legs = *arrayOf(distanceLeg("C", "D", 20.0)))
    private val duties = listOf(dec31, jan1)

    @Test fun sumsOnlyEnteredDistancesAndCountsMissingLegs() {
        assertEquals(DistanceTotal(100.5, 1), DistanceTotals.forDuty(dec31))
        assertEquals(DistanceTotal(100.5, 1), DistanceTotals.forDay(duties, dec31.date))
        assertEquals(DistanceTotal(20.0, 0), DistanceTotals.forMonth(duties, YearMonth.of(2026, 1)))
        assertEquals(DistanceTotal(100.5, 1), DistanceTotals.forYear(duties, 2025))
        assertEquals(DistanceTotal(120.5, 1), DistanceTotals.total(duties))
    }
}
