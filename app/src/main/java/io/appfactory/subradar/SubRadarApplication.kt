package io.appfactory.subradar

import android.app.Application
import io.appfactory.subradar.data.scheduler.AlertNotifierRegistry
import io.appfactory.subradar.platform.RenewalNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SubRadarApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        RenewalNotificationHelper.ensureChannel(this)
        AlertNotifierRegistry.handler = { context, alerts ->
            RenewalNotificationHelper.showDueAlerts(context, alerts)
        }
        appScope.launch {
            container.subscriptionRepository.seedStarterDataIfNeeded()
            val prefs = container.userPreferencesRepository.current()
            if (prefs.notificationsEnabled) {
                container.renewalAlertScheduler.scheduleDailyChecks()
            }
        }
    }
}
