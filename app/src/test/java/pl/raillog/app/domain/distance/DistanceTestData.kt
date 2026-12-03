package pl.raillog.app.domain.distance

import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import java.time.LocalDate

internal fun distanceDuty(
    day: LocalDate = LocalDate.of(2026, 1, 1),
    updatedAt: Long = 0,
    vararg legs: DutyLeg
) = Duty(date = day, updatedAt = updatedAt, legs = legs.toList())

internal fun distanceLeg(start: String, end: String, km: Double? = null) =
    DutyLeg(startStation = start, endStation = end, distanceKm = km)
