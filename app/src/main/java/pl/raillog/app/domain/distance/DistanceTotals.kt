package pl.raillog.app.domain.distance

import pl.raillog.app.domain.model.Duty
import java.time.LocalDate
import java.time.YearMonth

data class DistanceTotal(val kilometers: Double, val legsWithoutDistance: Int)

object DistanceTotals {
    fun forDuty(duty: Duty): DistanceTotal = from(duty.legs.filterNot { it.isPassenger }.map { it.distanceKm })

    fun forDay(duties: List<Duty>, date: LocalDate): DistanceTotal =
        from(duties.filter { it.date == date }.flatMap { duty -> duty.legs.filterNot { it.isPassenger }.map { it.distanceKm } })

    fun forMonth(duties: List<Duty>, month: YearMonth): DistanceTotal =
        from(duties.filter { YearMonth.from(it.date) == month }.flatMap { duty -> duty.legs.filterNot { it.isPassenger }.map { it.distanceKm } })

    fun forYear(duties: List<Duty>, year: Int): DistanceTotal =
        from(duties.filter { it.date.year == year }.flatMap { duty -> duty.legs.filterNot { it.isPassenger }.map { it.distanceKm } })

    fun total(duties: List<Duty>): DistanceTotal =
        from(duties.flatMap { duty -> duty.legs.filterNot { it.isPassenger }.map { it.distanceKm } })

    private fun from(distances: List<Double?>) = DistanceTotal(
        kilometers = distances.filterNotNull().sum(),
        legsWithoutDistance = distances.count { it == null }
    )
}
