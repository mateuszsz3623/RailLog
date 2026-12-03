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
import java.io.File
import java.time.LocalDate

class StationSuggestionTest {
    @Test
    fun stationHintsMatchPolishPrefixPreserveSpellingDeduplicateAndLimitSix() = runBlocking {
        val dao = StationSuggestionFakeDao(listOf(
            DutyEntity(id = 1, date = LocalDate.of(2026, 12, 1), routeSegments = listOf("Łódź Fabryczna", "Warszawa Centralna")),
            DutyEntity(id = 2, date = LocalDate.of(2026, 11, 1), legs = listOf(
                pl.raillog.app.domain.model.DutyLeg(startStation = "Lodz Fabryczna", endStation = "Lublin")
            )),
            DutyEntity(id = 3, date = LocalDate.of(2026, 10, 1), legs = listOf(
                pl.raillog.app.domain.model.DutyLeg(startStation = "Łódź Kaliska", endStation = "Poznań")
            )),
            DutyEntity(id = 4, date = LocalDate.of(2026, 9, 1), legs = listOf(
                pl.raillog.app.domain.model.DutyLeg(startStation = "Lębork", endStation = "Gdańsk")
            )),
            DutyEntity(id = 5, date = LocalDate.of(2026, 8, 1), legs = listOf(
                pl.raillog.app.domain.model.DutyLeg(startStation = "Leszno", endStation = "Toruń")
            )),
            DutyEntity(id = 6, date = LocalDate.of(2026, 7, 1), legs = listOf(
                pl.raillog.app.domain.model.DutyLeg(startStation = "Legnica", endStation = "Bydgoszcz")
            )),
            DutyEntity(id = 7, date = LocalDate.of(2026, 6, 1), legs = listOf(
                pl.raillog.app.domain.model.DutyLeg(startStation = "Lubliniec", endStation = "Olsztyn")
            ))
        ))
        val repository = DutyRepositoryImpl(dao, AutoBackupStore(File(System.getProperty("java.io.tmpdir"), "station-suggestion-test")))
        val results = repository.getStationSuggestions("loDZ").first()
        assertEquals(listOf("Łódź Fabryczna", "Łódź Kaliska"), results)
        assertEquals(
            listOf("Łódź Fabryczna", "Lublin", "Łódź Kaliska", "Lębork", "Leszno", "Legnica"),
            repository.getStationSuggestions("l").first()
        )
    }
}

private class StationSuggestionFakeDao(private val duties: List<DutyEntity>) : DutyDao {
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
