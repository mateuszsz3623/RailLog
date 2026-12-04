package pl.raillog.app.presentation.dutyform

import pl.raillog.app.core.util.VehicleStringParser

data class VehicleSuggestion(
    val value: String,
    val isFullVehicle: Boolean
)

object VehicleSuggestions {
    fun combine(recentVehicles: List<String>, frequentSeries: List<String>): List<VehicleSuggestion> {
        val seen = mutableSetOf<Pair<String, String>>()
        val recent = recentVehicles.asSequence()
            .mapNotNull(::parseSuggestion)
            .filter { seen.add(it.first) }
            .take(3)
            .map { it.second }
            .toList()
        val frequent = frequentSeries.asSequence()
            .mapNotNull(::parseSuggestion)
            .filter { seen.add(it.first) }
            .take(4)
            .map { it.second }
            .toList()
        return recent + frequent
    }

    fun apply(currentVehicle: String, suggestion: VehicleSuggestion): String {
        if (suggestion.isFullVehicle) return suggestion.value
        val (_, number) = VehicleStringParser.normalizeSeriesAndNumber(currentVehicle, null)
        return VehicleStringParser.format(suggestion.value, number)
    }

    fun isSelected(currentVehicle: String, suggestion: VehicleSuggestion): Boolean {
        if (suggestion.isFullVehicle) return currentVehicle.equals(suggestion.value, ignoreCase = true)
        val currentSeries = VehicleStringParser.extractVehicleType(currentVehicle)
        return currentSeries.equals(suggestion.value, ignoreCase = true)
    }

    private fun parseSuggestion(rawValue: String): Pair<Pair<String, String>, VehicleSuggestion>? {
        val value = rawValue.trim()
        if (value.isBlank()) return null
        val (series, number) = VehicleStringParser.normalizeSeriesAndNumber(value, null)
        if (series.isBlank()) return null
        val canonicalValue = VehicleStringParser.format(series, number)
        val suggestion = VehicleSuggestion(value = canonicalValue, isFullVehicle = number.isNotBlank())
        return (series.uppercase() to number.uppercase()) to suggestion
    }
}
