package pl.raillog.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.raillog.app.presentation.dutyform.VehicleSuggestion
import pl.raillog.app.presentation.dutyform.VehicleSuggestions

class VehicleSuggestionsTest {
    @Test
    fun combinesHintsWithoutCaseInsensitiveDuplicatesButKeepsFullVehicles() {
        val suggestions = VehicleSuggestions.combine(
            recentVehicles = listOf("EU160", "eu160", "EU160-041", "EP09-046"),
            frequentSeries = listOf("eu160", "EP09", "ep09", "ET42")
        )

        assertEquals(
            listOf("EU160", "EU160-041", "EP09-046", "EP09", "ET42"),
            suggestions.map { it.value }
        )
        assertEquals(listOf(false, true, true, false, false), suggestions.map { it.isFullVehicle })
    }

    @Test
    fun selectingSeriesPreservesTypedNumberAndFullVehicleSelectsItsExactValue() {
        val series = VehicleSuggestion("EU160", isFullVehicle = false)
        val fullVehicle = VehicleSuggestion("EU160-041", isFullVehicle = true)

        assertEquals("EU160-041", VehicleSuggestions.apply("EU160-041", series))
        assertEquals("EP09-041", VehicleSuggestions.apply("EU160/041", series.copy(value = "EP09")))
        assertEquals("EU160-041", VehicleSuggestions.apply("EP09-025", fullVehicle))
        assertTrue(VehicleSuggestions.isSelected("eu160-041", series))
        assertFalse(VehicleSuggestions.isSelected("EU160-042", fullVehicle))
    }
}
