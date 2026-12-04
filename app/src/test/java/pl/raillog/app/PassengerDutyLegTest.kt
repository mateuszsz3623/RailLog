package pl.raillog.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.raillog.app.core.database.Converters
import pl.raillog.app.domain.distance.DistanceBackfill
import pl.raillog.app.domain.distance.DistanceTotals
import pl.raillog.app.domain.distance.RouteDistanceMemory
import pl.raillog.app.domain.distance.RouteKey
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import pl.raillog.app.domain.model.toDomain
import pl.raillog.app.domain.model.toEntity
import pl.raillog.app.presentation.dutyform.DutyFormState
import pl.raillog.app.presentation.dutyform.FormError
import pl.raillog.app.presentation.dutyform.LegFormState
import pl.raillog.app.presentation.dutyform.toDutyLeg
import pl.raillog.app.presentation.dutyform.toLegFormState
import pl.raillog.app.presentation.dutyform.dutyVehicleFallback
import pl.raillog.app.presentation.dutyform.suggestRouteDistances
import pl.raillog.app.presentation.dutyform.validateDutyForm
import java.time.LocalDate

class PassengerDutyLegTest {
    @Test
    fun serializesPassengerFlagAndOldJsonDefaultsToRegularLeg() {
        val converter = Converters()
        val stored = converter.fromDutyLegList(listOf(DutyLeg("A", "B", isPassenger = true)))
        assertTrue(converter.toDutyLegList(stored).single().isPassenger)
        assertFalse(converter.toDutyLegList("[{\"startStation\":\"A\",\"endStation\":\"B\"}]").single().isPassenger)
    }

    @Test
    fun passengerFormOnlyPersistsRouteAndFlagAndSurvivesCopyAndEntityRoundTrip() {
        val form = LegFormState(
            startStation = " A ", endStation = " B ", trainNumber = "IC 123",
            vehicle = "EU160-025", distanceKm = "48,5", isPassenger = true
        )
        val leg = form.toDutyLeg(distanceEnabled = true)
        assertEquals("A", leg.startStation)
        assertEquals("B", leg.endStation)
        assertTrue(leg.isPassenger)
        assertEquals("", leg.trainNumber)
        assertNull(leg.vehicleSeries)
        assertNull(leg.vehicleNumber)
        assertNull(leg.distanceKm)

        val copied = leg.toLegFormState()
        assertTrue(copied.isPassenger)
        val reloaded = Duty(id = 1, date = LocalDate.now(), legs = listOf(leg)).toEntity().toDomain().legs.single()
        assertEquals(leg, reloaded)
    }

    @Test
    fun entityConversionStripsHiddenPassengerDataAndSummaryVehicleFallbackCannotLeakIt() {
        val dirtyPassenger = DutyLeg(
            "A", "B", trainNumber = "hidden", vehicleSeries = "EU160", vehicleNumber = "025",
            distanceKm = 44.0, isPassenger = true
        )
        val passengerOnly = Duty(
            id = 5, date = LocalDate.now(), vehicleSeries = "EU160", vehicleNumber = "025",
            legs = listOf(dirtyPassenger)
        ).toEntity()

        assertNull(passengerOnly.vehicleSeries)
        assertNull(passengerOnly.vehicleNumber)
        assertEquals("", passengerOnly.legs.single().trainNumber)
        assertNull(passengerOnly.legs.single().vehicleSeries)
        assertNull(passengerOnly.legs.single().distanceKm)
        assertEquals(null to null, dutyVehicleFallback(listOf(dirtyPassenger), "EU160", "025"))

        val normal = DutyLeg("B", "C", trainNumber = "IC 1", vehicleSeries = "EP09", vehicleNumber = "001")
        assertEquals("EP09" to "001", dutyVehicleFallback(listOf(dirtyPassenger, normal), "EU160", "025"))
        assertEquals("EU160" to "025", dutyVehicleFallback(emptyList(), "EU160", "025"))
    }

    @Test
    fun passengerLegDoesNotCountAsMissingKmOrFeedMemoryOrBackfill() {
        val passenger = DutyLeg("A", "B", distanceKm = 999.0, isPassenger = true)
        val regular = DutyLeg("B", "C", distanceKm = null)
        val duty = Duty(id = 1, date = LocalDate.now(), legs = listOf(passenger, regular))

        assertEquals(0.0, DistanceTotals.forDuty(duty).kilometers, 0.0)
        assertEquals(1, DistanceTotals.forDuty(duty).legsWithoutDistance)
        assertTrue(RouteDistanceMemory.build(listOf(duty)).isEmpty())
        assertTrue(DistanceBackfill.plan(listOf(duty), mapOf(RouteKey.of("A", "B")!! to 45.0)).duties.isEmpty())
    }

    @Test
    fun hiddenInvalidKilometersDoNotFailValidationAndPassengerOnlyKeepsRoute() {
        val passenger = LegFormState(
            startStation = "A", endStation = "B", trainNumber = "hidden", vehicle = "hidden",
            distanceKm = "not km", isPassenger = true
        )
        val errors = validateDutyForm(DutyFormState(startTime = "06:00", endTime = "14:00", legs = listOf(passenger)))

        assertFalse(errors.any { it is FormError.InvalidKm })
        assertEquals(null, passenger.toDutyLeg(distanceEnabled = true).distanceKm)
    }

    @Test
    fun routeSuggestionsDoNotPopulatePassengerKilometers() {
        val state = DutyFormState(legs = listOf(LegFormState(
            startStation = "A", endStation = "B", isPassenger = true
        )))
        val result = suggestRouteDistances(
            state,
            mapOf(RouteKey.of("A", "B")!! to 50.0),
            enabled = true
        )

        assertEquals("", result.legs.single().distanceKm)
        assertTrue(result.legs.single().isPassenger)
    }

    @Test
    fun passengerMarkerDoesNotChangeGroupingRouteAndMarksOnlyPassengerSegments() {
        val ordinary = Duty(id = 1, date = LocalDate.now(), legs = listOf(DutyLeg("A", "A")))
        val mixed = Duty(id = 2, date = LocalDate.now(), legs = listOf(
            DutyLeg("A", "B", isPassenger = true), DutyLeg("B", "C")
        ))
        val startOnly = Duty(id = 3, date = LocalDate.now(), legs = listOf(DutyLeg(startStation = "A", isPassenger = true)))

        assertEquals(ordinary.displayRoute, ordinary.displayRouteWithPassengers)
        assertEquals("A → B (PAS) → C", mixed.displayRouteWithPassengers)
        assertEquals("A (PAS)", startOnly.displayRouteWithPassengers)
        assertEquals(listOf("EU160"), Duty(
            id = 4, date = LocalDate.now(), vehicleSeries = "EU999", legs = listOf(
                DutyLeg("A", "B", vehicleSeries = "EU160", isPassenger = false),
                DutyLeg("B", "C", vehicleSeries = "EU999", isPassenger = true)
            )
        ).vehicleTypes)
    }
}
