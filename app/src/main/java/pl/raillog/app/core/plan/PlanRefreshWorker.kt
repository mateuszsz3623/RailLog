package pl.raillog.app.core.plan

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import pl.raillog.app.RailLogApplication
import pl.raillog.app.core.util.AppPreferences
import pl.raillog.app.domain.plan.PlanContentException
import pl.raillog.app.domain.plan.PlanDownloadException
import pl.raillog.app.domain.plan.PlanHttpException
import java.util.concurrent.TimeUnit

class PlanRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? RailLogApplication ?: return Result.failure()
        val prefs = AppPreferences(applicationContext)
        if (prefs.planLinkSnapshot().url.isBlank()) return Result.success()
        return try {
            when (PlanRefreshCoordinator.refreshSavedLink(applicationContext, app.planRepository, prefs)) {
                is PlanRefreshOutcome.Updated, PlanRefreshOutcome.NoLink, PlanRefreshOutcome.Stale -> Result.success()
                PlanRefreshOutcome.NoDuties -> Result.failure()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: PlanContentException) {
            Result.failure()
        } catch (e: PlanHttpException) {
            if (e.statusCode == 408 || e.statusCode == 429 || e.statusCode >= 500) Result.retry() else Result.failure()
        } catch (e: PlanDownloadException) {
            if (e.message?.startsWith("Brak połączenia") == true) Result.retry() else Result.failure()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val PERIODIC_WORK = "plan_link_refresh_periodic"
        const val IMMEDIATE_WORK = "plan_link_refresh_now"
        private val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun schedule(context: Context) {
            val link = AppPreferences(context).planLinkSnapshot()
            if (link.url.isBlank() || link.candidateInProgress) return
            val request = PeriodicWorkRequestBuilder<PlanRefreshWorker>(12, TimeUnit.HOURS)
                .setConstraints(constraints).setInitialDelay(12, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        fun runNow(context: Context) {
            val link = AppPreferences(context).planLinkSnapshot()
            if (link.url.isBlank() || link.candidateInProgress) return
            val request = OneTimeWorkRequestBuilder<PlanRefreshWorker>().setConstraints(constraints).build()
            WorkManager.getInstance(context).enqueueUniqueWork(IMMEDIATE_WORK, ExistingWorkPolicy.REPLACE, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK)
            WorkManager.getInstance(context).cancelUniqueWork(IMMEDIATE_WORK)
        }
    }
}
