package pl.raillog.app.domain.distance

import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/** Fare computed independently per counted leg, with half a grosz rounded upward. */
object KilometerAmounts {
    data class Total(val grosze: BigInteger, val countedLegs: Int)
    fun forLeg(leg: DutyLeg, rateGrosz: Long): Total {
        require(rateGrosz > 0)
        val km = leg.distanceKm?.takeIf { !leg.isPassenger && it.isFinite() && it >= 0.0 } ?: return Total(BigInteger.ZERO, 0)
        val amount = BigDecimal.valueOf(km).multiply(BigDecimal.valueOf(rateGrosz))
            .setScale(0, RoundingMode.HALF_UP).toBigIntegerExact()
        return Total(amount, 1)
    }
    fun forDuty(duty: Duty, rateGrosz: Long) = forDuties(listOf(duty), rateGrosz)
    fun forDuties(duties: List<Duty>, rateGrosz: Long): Total {
        require(rateGrosz > 0)
        var total = BigInteger.ZERO
        var count = 0
        duties.asSequence().flatMap { it.legs.asSequence() }
            .forEach { leg ->
                val part = forLeg(leg, rateGrosz)
                total = total.add(part.grosze)
                count += part.countedLegs
            }
        return Total(total, count)
    }
    fun format(grosze: BigInteger): String {
        val amount = BigDecimal(grosze, 2)
        return NumberFormat.getNumberInstance(Locale("pl", "PL")).apply {
            minimumFractionDigits = 2; maximumFractionDigits = 2
        }.format(amount) + " zł"
    }
}
