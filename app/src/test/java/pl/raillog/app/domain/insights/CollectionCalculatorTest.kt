package pl.raillog.app.domain.insights

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import java.time.LocalDate

class CollectionCalculatorTest {
    @Test
    fun keepsSeriesWithoutNumbersAndCountsNumberAndStationOncePerDuty() {
        val firstDuty = Duty(
            date = LocalDate.of(2025, 1, 2),
            vehicleSeries = "ED160",
            vehicleNumber = "01",
            legs = listOf(
                DutyLeg("A", "B", vehicleSeries = "ED160", vehicleNumber = "01"),
                DutyLeg("B", "A", vehicleSeries = "ET22")
            )
        )
        val secondDuty = Duty(
            date = LocalDate.of(2025, 1, 3),
            vehicleSeries = "ED160",
            vehicleNumber = "02",
            legs = listOf(DutyLeg("A", "C"))
        )

        val result = CollectionCalculator.calculate(listOf(secondDuty, firstDuty))
        val ed160 = result.series.first { it.series == "ED160" }
        val et22 = result.series.first { it.series == "ET22" }
        val stationA = result.stations.first { it.station == "A" }

        assertEquals(LocalDate.of(2025, 1, 2), ed160.firstDuty)
        assertEquals(listOf("01", "02"), ed160.vehicles.map { it.number })
        assertEquals(1, ed160.vehicles.first { it.number == "01" }.dutyCount)
        assertEquals(emptyList<VehicleCollection>(), et22.vehicles)
        assertEquals(LocalDate.of(2025, 1, 2), et22.firstDuty)
        assertEquals(LocalDate.of(2025, 1, 2), stationA.firstVisited)
        assertEquals(2, stationA.dutyCount)
    }

    @Test
    fun missingOrUnknownSeriesWithNumberDoesNotCreateSeriesOrVehicle() {
        val duty = Duty(
            date = LocalDate.of(2025, 2, 1),
            vehicleNumber = "007",
            legs = listOf(DutyLeg(startStation = "A", vehicleSeries = "—"))
        )

        val result = CollectionCalculator.calculate(listOf(duty))

        assertEquals(emptyList<SeriesCollection>(), result.series)
    }
}
