package io.appfactory.subradar.data.scheduler

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.appfactory.subradar.data.local.SubRadarDatabase
import io.appfactory.subradar.data.local.toDomain
import io.appfactory.subradar.data.preferences.UserPreferencesRepository
import io.appfactory.subradar.domain.engine.RenewalAlertPlanner
import io.appfactory.subradar.domain.model.AlertTrigger
import java.time.LocalDate
import java.util.concurrent.TimeUnit

interface RenewalAlertScheduler {
    fun scheduleDailyChecks()

    fun cancelScheduledChecks()

    suspend fun evaluateDueAlertsNow(today: LocalDate = LocalDate.now()): List<AlertTrigger>
}

class WorkManagerRenewalAlertScheduler(
    private val context: Context,
    private val database: SubRadarDatabase,
    private val preferencesRepository: UserPreferencesRepository,
) : RenewalAlertScheduler {
    override fun scheduleDailyChecks() {
        val request =
            PeriodicWorkRequestBuilder<RenewalAlertWorker>(
                repeatInterval = 12,
                repeatIntervalTimeUnit = TimeUnit.HOURS,
            ).build()
        runCatching {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }

    override fun cancelScheduledChecks() {
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }

    override suspend fun evaluateDueAlertsNow(today: LocalDate): List<AlertTrigger> {
        val prefs = preferencesRepository.current()
        val subscriptions = database.subscriptionDao().getAll().map { it.toDomain() }
        return RenewalAlertPlanner.dueAlerts(
            subscriptions = subscriptions,
            today = today,
            notificationsEnabled = prefs.notificationsEnabled,
        )
    }

    companion object {
        const val WORK_NAME = "subradar_renewal_alert_check"
    }
}

class RenewalAlertWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val db = SubRadarDatabase.getInstance(applicationContext)
        val prefsRepo = UserPreferencesRepository(applicationContext)
        val prefs = prefsRepo.current()
        if (!prefs.notificationsEnabled) return Result.success()

        val subscriptions = db.subscriptionDao().getAll().map { it.toDomain() }
        val alerts =
            RenewalAlertPlanner.dueAlerts(
                subscriptions = subscriptions,
                today = LocalDate.now(),
                notificationsEnabled = true,
            )
        AlertNotifierRegistry.onAlertsEvaluated(applicationContext, alerts)
        return Result.success()
    }
}

/**
 * Allows Stage 2 notification receiver/dispatcher to plug into [RenewalAlertWorker] cleanly.
 */
object AlertNotifierRegistry {
    @Volatile
    var handler: ((Context, List<AlertTrigger>) -> Unit)? = null

    fun onAlertsEvaluated(context: Context, alerts: List<AlertTrigger>) {
        handler?.invoke(context, alerts)
    }
}
