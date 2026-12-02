package pl.raillog.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import pl.raillog.app.core.database.RailLogDatabase
import pl.raillog.app.core.database.entity.DutyEntity
import pl.raillog.app.core.util.AutoBackupStore
import pl.raillog.app.data.repository.DutyRepositoryImpl
import pl.raillog.app.domain.model.Duty
import pl.raillog.app.domain.model.DutyLeg
import pl.raillog.app.domain.model.toDomain
import pl.raillog.app.domain.model.toEntity
import java.io.File
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, sdk = [35])
class RestoreDutyTest {
    @Test
    fun restoresSameIdAndAllSegmentsAfterDeletion() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, RailLogDatabase::class.java).allowMainThreadQueries().build()
        try {
            val original = sampleDuty()
            database.dutyDao().insertDuty(original.toEntity())
            database.dutyDao().deleteDutyById(original.id)
            val repository = DutyRepositoryImpl(database.dutyDao(), AutoBackupStore(File(context.cacheDir, "restore-duty-test")))

            assertTrue(repository.restoreDuty(original).isSuccess)
            val restored = database.dutyDao().getAllDutiesSnapshot().single().toDomain()
            assertEquals(original.id, restored.id)
            assertEquals(original.date, restored.date)
            assertEquals(original.legs, restored.legs)
            assertEquals(original.startTime, restored.startTime)
            assertEquals(original.endTime, restored.endTime)
            assertEquals(original.notes, restored.notes)
        } finally {
            database.close()
        }
    }

    @Test
    fun collisionDoesNotReplaceDifferentDuty() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, RailLogDatabase::class.java).allowMainThreadQueries().build()
        try {
            val original = sampleDuty()
            val conflicting = sampleDuty().copy(
                date = LocalDate.of(2026, 8, 1),
                legs = listOf(DutyLeg(startStation = "Kraków", endStation = "Gdańsk", trainNumber = "IC 9"))
            )
            database.dutyDao().insertDuty(conflicting.toEntity())
            val repository = DutyRepositoryImpl(database.dutyDao(), AutoBackupStore(File(context.cacheDir, "restore-duty-conflict-test")))

            assertTrue(repository.restoreDuty(original).isFailure)
            val stored = database.dutyDao().getAllDutiesSnapshot().single().toDomain()
            assertEquals(conflicting.date, stored.date)
            assertEquals(conflicting.legs, stored.legs)
        } finally {
            database.close()
        }
    }

    private fun sampleDuty() = Duty(
        id = 42L,
        date = LocalDate.of(2026, 11, 17),
        startTime = "05:20",
        endTime = "12:45",
        dutyDurationMinutes = 445,
        legs = listOf(
            DutyLeg("Warszawa Wschodnia", "Łódź Fabryczna", "IC 1120", "EU160", "018"),
            DutyLeg("Łódź Fabryczna", "Poznań Główny", "IC 3812", "EU160", "018")
        ),
        overtimeMinutes = 35,
        notes = "Test notatki",
        createdAt = 1234L,
        updatedAt = 5678L
    )
}
