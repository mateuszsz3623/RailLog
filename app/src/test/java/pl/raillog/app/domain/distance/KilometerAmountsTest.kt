package pl.raillog.app.domain.distance

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import java.time.LocalDate
import java.time.YearMonth
import java.math.BigInteger

class KilometerAmountsTest {
    private fun duty(vararg legs: DutyLeg) = Duty(date = LocalDate.of(2026, 1, 2), legs = legs.toList())
    @Test fun perLegHalfGroszRoundsUpAndSumsRoundedLegs() {
        val result = KilometerAmounts.forDuties(listOf(duty(DutyLeg(distanceKm = .01), DutyLeg(distanceKm = .01))), 50)
        assertEquals(BigInteger.valueOf(2L), result.grosze)
    }
    @Test fun fractionalKilometersAndPassengersAreHandled() {
        val result = KilometerAmounts.forDuty(duty(DutyLeg(distanceKm = 150.0), DutyLeg(distanceKm = 100.0), DutyLeg(distanceKm = 900.0, isPassenger = true)), 45)
        assertEquals(BigInteger.valueOf(11250L), result.grosze)
        assertEquals(2, result.countedLegs)
    }
    @Test fun missingDistanceHasNoAmountButZeroRoundedAmountIsValid() {
        assertEquals(0, KilometerAmounts.forDuty(duty(DutyLeg()), 45).countedLegs)
        val result = KilometerAmounts.forDuty(duty(DutyLeg(distanceKm = .001)), 1)
        assertEquals(1, result.countedLegs)
        assertEquals(BigInteger.ZERO, result.grosze)
    }
    @Test fun formatUsesPolishDecimals() { assertEquals("67,50 zł", KilometerAmounts.format(BigInteger.valueOf(6750))) }

    @Test fun periodTotalsIncludeOnlyDutiesFromThatMonth() {
        val duties = listOf(
            Duty(date = LocalDate.of(2026, 1, 2), legs = listOf(DutyLeg(distanceKm = 100.0))),
            Duty(date = LocalDate.of(2026, 1, 30), legs = listOf(DutyLeg(distanceKm = 50.0))),
            Duty(date = LocalDate.of(2026, 2, 1), legs = listOf(DutyLeg(distanceKm = 200.0)))
        )
        val january = duties.filter { YearMonth.from(it.date) == YearMonth.of(2026, 1) }
        assertEquals(BigInteger.valueOf(6750), KilometerAmounts.forDuties(january, 45L).grosze)
    }
}
