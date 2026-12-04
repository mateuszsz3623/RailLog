package pl.raillog.app.domain.distance

import pl.raillog.app.domain.model.Duty

object RouteDistanceMemory {
    fun build(duties: List<Duty>): Map<String, Double> {
        val memory = linkedMapOf<String, Double>()
        duties.sortedWith(compareBy<Duty> { it.date }.thenBy { it.updatedAt }).forEach { duty ->
            duty.legs.forEach legLoop@{ leg ->
                if (leg.isPassenger) return@legLoop
                val distance = leg.distanceKm ?: return@legLoop
                val key = RouteKey.of(leg.startStation, leg.endStation) ?: return@legLoop
                memory[key] = distance
            }
        }
        return memory
    }
}
