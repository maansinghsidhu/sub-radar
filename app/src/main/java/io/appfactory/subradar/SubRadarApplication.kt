package io.appfactory.subradar

import android.app.Application
import io.appfactory.subradar.data.scheduler.AlertNotifierRegistry
import io.appfactory.subradar.platform.RenewalNotificationHelper

class SubRadarApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        RenewalNotificationHelper.ensureChannel(this)
        AlertNotifierRegistry.handler = { context, alerts ->
            RenewalNotificationHelper.showDueAlerts(context, alerts)
        }
    }
}
