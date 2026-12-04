package pl.raillog.app.domain.insights

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import java.time.LocalDate

class MilestonesCalculatorTest {
    @Test
    fun recordsCrossingDatesAndUsesTenthKilometerPrecision() {
        val history = listOf(
            Duty(
                date = LocalDate.of(2025, 1, 1),
                startTime = "22:00",
                endTime = "23:00",
                dutyDurationMinutes = 60,
                vehicleSeries = "ED160",
                legs = listOf(DutyLeg("A", "B", distanceKm = 999.9))
            ),
            Duty(
                date = LocalDate.of(2025, 1, 2),
                startTime = "08:00",
                endTime = "09:00",
                dutyDurationMinutes = 60,
                legs = listOf(DutyLeg("B", "C", distanceKm = 0.1))
            )
        )

        val milestones = MilestonesCalculator.calculate(history, distanceEnabled = true)
        val dutyMilestone = milestones.achieved.first { it.category == MilestoneCategory.DUTIES }

        assertEquals(LocalDate.of(2025, 1, 1), dutyMilestone.achievedOn)
        assertTrue(
            milestones.achieved.any {
                it.category == MilestoneCategory.DISTANCE &&
                    it.threshold == 1000.0 &&
                    it.achievedOn == LocalDate.of(2025, 1, 2)
            }
        )
        assertEquals(
            0.2,
            milestones.progress.first { it.category == MilestoneCategory.DUTIES }.progress,
            0.0001
        )
    }

    @Test
    fun disablingDistanceRemovesEarnedAndNextDistanceMilestones() {
        val history = listOf(
            Duty(
                date = LocalDate.of(2025, 1, 1),
                legs = listOf(DutyLeg("A", "B", distanceKm = 1000.0))
            )
        )

        val milestones = MilestonesCalculator.calculate(history, distanceEnabled = false)

        assertFalse(milestones.achieved.any { it.category == MilestoneCategory.DISTANCE })
        assertFalse(milestones.progress.any { it.category == MilestoneCategory.DISTANCE })
    }
}
