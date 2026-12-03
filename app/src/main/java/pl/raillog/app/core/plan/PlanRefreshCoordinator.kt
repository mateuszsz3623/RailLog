package pl.raillog.app.core.plan

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import pl.raillog.app.RailLogApplication
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.domain.plan.PlanDownloadClient
import pl.raillog.app.domain.plan.PlanImporter
import pl.raillog.app.domain.plan.PlanUrl
import pl.raillog.app.domain.repository.PlanImportSummary
import pl.raillog.app.domain.repository.PlanRepository

sealed interface PlanRefreshOutcome {
    data class Updated(val summary: PlanImportSummary, val refreshedAt: Long, val url: String) : PlanRefreshOutcome
    data object NoLink : PlanRefreshOutcome
    data object NoDuties : PlanRefreshOutcome
    data object Stale : PlanRefreshOutcome
}

/** Serializes plan commits and invalidates downloads when another plan source takes ownership. */
object PlanRefreshCoordinator {
    private val commitMutex = Mutex()
    private val savedRefreshMutex = Mutex()

    fun recoverInterruptedCandidate(prefs: AppPreferences): Boolean = prefs.recoverInterruptedPlanLinkChange()

    suspend fun reserveCandidate(prefs: AppPreferences): Long = commitMutex.withLock {
        prefs.beginPlanLinkChange()
    }

    suspend fun finishCandidate(prefs: AppPreferences, generation: Long): Boolean = commitMutex.withLock {
        prefs.finishPlanLinkChange(generation)
    }

    suspend fun disconnect(context: Context?, prefs: AppPreferences) {
        commitMutex.withLock { prefs.disconnectPlanLink() }
        context?.let(PlanRefreshWorker::cancel)
    }

    suspend fun importFile(text: String, repository: PlanRepository, prefs: AppPreferences): PlanImportSummary? =
        PlanImporter.importText(text) { events ->
            commitMutex.withLock {
                prefs.invalidatePlanLinkRefresh()
                repository.importPlan(events)
            }
        }

    suspend fun clearPlan(repository: PlanRepository, prefs: AppPreferences) = commitMutex.withLock {
        prefs.invalidatePlanLinkRefresh()
        repository.clearPlan()
    }

    suspend fun refreshCandidate(
        context: Context,
        url: String,
        generation: Long,
        repository: PlanRepository,
        prefs: AppPreferences
    ): PlanRefreshOutcome {
        if (!prefs.isCurrentPlanLinkCandidate(generation)) return PlanRefreshOutcome.Stale
        val icsText = withContext(Dispatchers.IO) { PlanDownloadClient.download(url) }
        if (!prefs.isCurrentPlanLinkCandidate(generation)) return PlanRefreshOutcome.Stale
        val committed = PlanImporter.importText(icsText) { events ->
            commitMutex.withLock {
                if (!prefs.isCurrentPlanLinkCandidate(generation)) return@withLock null
                val summary = repository.importPlan(events) ?: return@withLock null
                val refreshedAt = System.currentTimeMillis()
                if (!prefs.savePlanLinkIfCurrent(url, generation, refreshedAt)) return@withLock null
                afterImport(context)
                summary to refreshedAt
            }
        }
        val commit = committed ?: return if (prefs.isCurrentPlanLinkCandidate(generation)) {
            PlanRefreshOutcome.NoDuties
        } else PlanRefreshOutcome.Stale
        return PlanRefreshOutcome.Updated(commit.first, commit.second, url)
    }

    suspend fun refreshSavedLink(
        context: Context,
        repository: PlanRepository,
        prefs: AppPreferences
    ): PlanRefreshOutcome = savedRefreshMutex.withLock {
        val snapshot = prefs.planLinkSnapshot()
        if (snapshot.url.isBlank()) return PlanRefreshOutcome.NoLink
        if (snapshot.candidateInProgress) return PlanRefreshOutcome.Stale
        val url = try { PlanUrl.normalizeAndValidate(snapshot.url) }
        catch (_: IllegalArgumentException) { return PlanRefreshOutcome.NoLink }
        val icsText = withContext(Dispatchers.IO) { PlanDownloadClient.download(url) }
        if (!prefs.isCurrentSavedPlanLink(url, snapshot.generation)) return PlanRefreshOutcome.Stale
        val committed = PlanImporter.importText(icsText) { events ->
            commitMutex.withLock {
                if (!prefs.isCurrentSavedPlanLink(url, snapshot.generation)) return@withLock null
                val summary = repository.importPlan(events) ?: return@withLock null
                val refreshedAt = System.currentTimeMillis()
                if (!prefs.recordPlanLinkRefreshIfCurrent(url, snapshot.generation, refreshedAt)) return@withLock null
                afterImport(context)
                summary to refreshedAt
            }
        }
        val commit = committed ?: return if (prefs.isCurrentSavedPlanLink(url, snapshot.generation)) {
            PlanRefreshOutcome.NoDuties
        } else PlanRefreshOutcome.Stale
        PlanRefreshOutcome.Updated(commit.first, commit.second, url)
    }

    private fun afterImport(context: Context) {
        (context.applicationContext as? RailLogApplication)?.let { app ->
            app.requestReminderRefresh()
            app.requestWidgetRefresh()
            app.requestCalendarSync()
        }
    }
}
