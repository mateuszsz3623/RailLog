package pl.raillog.app.domain.distance

import pl.raillog.app.domain.model.Duty

data class BackfillResult(
    val duties: List<Duty>,
    val updatedLegCount: Int,
    val updatedDutyCount: Int
)

object DistanceBackfill {
    fun plan(duties: List<Duty>, memory: Map<String, Double>): BackfillResult {
        var updatedLegs = 0
        val changed = duties.mapNotNull { duty ->
            var dutyChanged = false
            val legs = duty.legs.map { leg ->
                if (leg.isPassenger) return@map leg
                if (leg.distanceKm != null) return@map leg
                val distance = RouteKey.of(leg.startStation, leg.endStation)?.let(memory::get)
                    ?: return@map leg
                dutyChanged = true
                updatedLegs++
                leg.copy(distanceKm = distance)
            }
            if (dutyChanged) duty.copy(legs = legs) else null
        }
        return BackfillResult(changed, updatedLegs, changed.size)
    }
}
