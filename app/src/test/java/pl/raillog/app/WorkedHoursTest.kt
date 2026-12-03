package pl.raillog.app

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import pl.raillog.app.core.database.dao.DutyDao
import pl.raillog.app.core.database.dao.RecentVehicleTuple
import pl.raillog.app.core.database.dao.VehicleCountTuple
import pl.raillog.app.core.database.entity.DutyEntity
import pl.raillog.app.core.util.AutoBackupStore
import pl.raillog.app.data.repository.DutyRepositoryImpl
import pl.raillog.app.presentation.dashboard.buildSixMonthWorkedMinutes
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

class WorkedHoursTest {
    @Test
    fun sumsWorkedTimeSeparatelyFromOvertimeAndFillsSixMonthGaps() = runBlocking {
        val current = YearMonth.now()
        val duties = listOf(
                // A stored duration with overtime: worked time must not include overtime twice.
                DutyEntity(date = current.atDay(2), startTime = "08:00", endTime = "14:00", dutyDurationMinutes = 360,
                    overtimeMinutes = 90, isWholeDutyOvertime = false),
                // Older records may only have a persisted duration.
                DutyEntity(date = current.minusMonths(2).atDay(4), dutyDurationMinutes = 245,
                    overtimeMinutes = 30, isWholeDutyOvertime = false),
                // A service with no recorded time must not lower the average.
                DutyEntity(date = current.atDay(5), dutyDurationMinutes = 0)
        )
        val dao = WorkedHoursFakeDutyDao(duties)
        val repository = DutyRepositoryImpl(dao, AutoBackupStore(File(System.getProperty("java.io.tmpdir"), "worked-hours-test")))
        val stats = repository.getStatistics().first()
        assertEquals(605, stats.totalWorkedMinutes)
        assertEquals(360, stats.currentMonthWorkedMinutes)
        assertEquals(120, stats.totalOvertimeMinutes)
        assertEquals(302, stats.averageDutyMinutes)
        assertEquals(List(7) { weekday -> duties.count { it.date.dayOfWeek.value - 1 == weekday } }, stats.weekdayDistribution)
        assertEquals(listOf(0f, 0f, 0f, 245f, 0f, 360f), buildSixMonthWorkedMinutes(stats, current))
    }
}

private class WorkedHoursFakeDutyDao(private val duties: List<DutyEntity>) : DutyDao {
    override fun getAllDuties(): Flow<List<DutyEntity>> = flowOf(duties)
    override fun getDutyById(id: Long): Flow<DutyEntity?> = flowOf(duties.firstOrNull { it.id == id })
    override suspend fun getDutyByIdDirect(id: Long): DutyEntity? = duties.firstOrNull { it.id == id }
    override fun getLatestDuty(): Flow<DutyEntity?> = flowOf(duties.maxByOrNull { it.date })
    override suspend fun insertDuty(duty: DutyEntity) = 0L
    override suspend fun insertDutyIfAbsent(duty: DutyEntity) = -1L
    override suspend fun insertAll(duties: List<DutyEntity>) = Unit
    override suspend fun updateDuty(duty: DutyEntity) = Unit
    override suspend fun updateDutyLegsIfUnchanged(id: Long, updatedAt: Long, newLegs: List<pl.raillog.app.domain.model.DutyLeg>) = 0
    override suspend fun deleteDuty(duty: DutyEntity) = Unit
    override suspend fun deleteDutyById(id: Long) = Unit
    override suspend fun deleteAllDuties() = Unit
    override suspend fun replaceAllDuties(duties: List<DutyEntity>) = Unit
    override fun getFrequentVehicleSeries(limit: Int): Flow<List<String>> = flowOf(emptyList())
    override fun getRecentVehicles(limit: Int): Flow<List<RecentVehicleTuple>> = flowOf(emptyList())
    override fun getVehicleSeriesStatistics(): Flow<List<VehicleCountTuple>> = flowOf(emptyList())
    override suspend fun getAllDutiesSnapshot(): List<DutyEntity> = duties
}
