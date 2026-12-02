package pl.raillog.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.raillog.app.presentation.dutyform.DutyFormState
import pl.raillog.app.presentation.dutyform.FormError
import pl.raillog.app.presentation.dutyform.LegFormState
import pl.raillog.app.presentation.dutyform.TimeField
import pl.raillog.app.presentation.dutyform.validateDutyForm

class DutyFormValidationTest {
    @Test
    fun emptyDutyNeedsBothTimeAndRouteDetails() {
        val errors = validateDutyForm(DutyFormState())
        assertTrue(errors.any { it is FormError.MissingTime && it.field == TimeField.START })
        assertTrue(errors.any { it is FormError.MissingTime && it.field == TimeField.END })
        assertTrue(errors.contains(FormError.MissingServiceDetails))
    }

    @Test
    fun bothTimesAllowDutyWithoutRouteDetails() {
        assertTrue(validateDutyForm(DutyFormState(startTime = "06:15", endTime = "14:30")).isEmpty())
        assertTrue(validateDutyForm(DutyFormState(startTime = "6", endTime = "14")).isEmpty())
    }

    @Test
    fun routeDetailsAllowMissingTimePair() {
        assertTrue(validateDutyForm(DutyFormState(legs = listOf(LegFormState(startStation = "Łódź")))).isEmpty())
    }

    @Test
    fun invalidEnteredTimeStillFailsAndBlankCounterpartIsReportedWhenNoRoute() {
        val errors = validateDutyForm(DutyFormState(startTime = "25:00"))
        assertTrue(errors.any { it is FormError.InvalidTime && it.field == TimeField.START })
        assertTrue(errors.any { it is FormError.MissingTime && it.field == TimeField.END })
        assertFalse(validateDutyForm(DutyFormState(startTime = "06:00", legs = listOf(LegFormState(trainNumber = "IC 123")))).isNotEmpty())
    }
}
