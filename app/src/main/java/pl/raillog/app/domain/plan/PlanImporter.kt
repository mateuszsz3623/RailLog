package pl.raillog.app.domain.plan

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.raillog.app.core.util.IcsEvent
import pl.raillog.app.core.util.IcsParser
import pl.raillog.app.domain.repository.PlanImportSummary
import pl.raillog.app.domain.repository.PlanRepository
import java.time.ZoneId

class InvalidPlanCalendarException : IllegalArgumentException("To nie jest plik kalendarza.")

object PlanImporter {
    fun isCalendarText(text: String): Boolean = text.contains("BEGIN:VCALENDAR", ignoreCase = true)

    fun parse(icsText: String): List<IcsEvent> {
        if (!isCalendarText(icsText)) throw InvalidPlanCalendarException()
        return IcsParser.parse(icsText)
    }

    suspend fun importText(
        icsText: String,
        repository: PlanRepository,
        zone: ZoneId = ZoneId.systemDefault()
    ): PlanImportSummary? {
        val events = withContext(Dispatchers.Default) { parse(icsText) }
        return repository.importPlan(events, zone)
    }

    suspend fun <T> importText(
        icsText: String,
        commit: suspend (List<IcsEvent>) -> T
    ): T {
        val events = withContext(Dispatchers.Default) { parse(icsText) }
        return commit(events)
    }
}
