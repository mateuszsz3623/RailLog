package pl.raillog.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.raillog.app.domain.distance.KmFormat
import pl.raillog.app.presentation.dutyform.DutyFormState
import pl.raillog.app.presentation.dutyform.FormError
import pl.raillog.app.presentation.dutyform.LegFormState
import pl.raillog.app.presentation.dutyform.validateDutyForm
import pl.raillog.app.presentation.dutyform.distanceForPersistence

class DutyFormKmTest {
    @Test
    fun parsesCommaDecimalAndAllowsEmptyDistance() {
        assertEquals(48.5, KmFormat.parse("48,5")!!, 0.0)
        assertTrue(validateDutyForm(DutyFormState(startTime = "06:00", endTime = "14:00")).isEmpty())
    }

    @Test
    fun invalidDistanceIsReportedForItsLeg() {
        val errors = validateDutyForm(DutyFormState(
            startTime = "06:00", endTime = "14:00",
            legs = listOf(LegFormState(distanceKm = "48,55"))
        ))
        assertTrue(errors.any { it is FormError.InvalidKm && it.legIndex == 0 })
    }

    @Test
    fun correctlyEnteredDistancePassesValidation() {
        assertFalse(validateDutyForm(DutyFormState(
            startTime = "06:00", endTime = "14:00",
            legs = listOf(LegFormState(startStation = "Warszawa", distanceKm = "48,5"))
        )).any { it is FormError.InvalidKm })
    }

    @Test
    fun disablingDistanceDoesNotWriteSuggestionsAndKeepsExistingKilometers() {
        val suggestion = LegFormState(distanceKm = "300", distanceFromMemory = true)
        val existing = LegFormState(distanceKm = "120,5")
        assertEquals(null, distanceForPersistence(suggestion, distanceEnabled = false))
        assertEquals(120.5, distanceForPersistence(existing, distanceEnabled = false)!!, 0.0)
    }
}
