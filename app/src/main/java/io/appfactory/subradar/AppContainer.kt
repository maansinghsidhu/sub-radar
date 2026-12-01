package io.appfactory.subradar

import android.content.Context
import io.appfactory.subradar.data.local.SubRadarDatabase
import io.appfactory.subradar.data.preferences.UserPreferencesRepository
import io.appfactory.subradar.data.repository.HouseholdAndRatesRepository
import io.appfactory.subradar.data.repository.SubscriptionRepository
import io.appfactory.subradar.data.scheduler.RenewalAlertScheduler
import io.appfactory.subradar.data.scheduler.WorkManagerRenewalAlertScheduler
import io.appfactory.subradar.platform.AccountAuthRepository
import io.appfactory.subradar.platform.EntitlementRepository
import io.appfactory.subradar.platform.LocalPreviewEntitlementRepository
import io.appfactory.subradar.platform.PlatformAccountAuthRepository

/**
 * Lightweight manual dependency graph for SubRadar.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: SubRadarDatabase by lazy { SubRadarDatabase.getInstance(appContext) }
    val userPreferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }
    val entitlementRepository: EntitlementRepository by lazy {
        LocalPreviewEntitlementRepository(appContext)
    }
    val accountAuthRepository: AccountAuthRepository by lazy {
        PlatformAccountAuthRepository(appContext)
    }
    val subscriptionRepository: SubscriptionRepository by lazy {
        SubscriptionRepository(
            database = database,
            preferencesRepository = userPreferencesRepository,
        )
    }
    val householdAndRatesRepository: HouseholdAndRatesRepository by lazy {
        HouseholdAndRatesRepository(
            database = database,
            preferencesRepository = userPreferencesRepository,
        )
    }
    val renewalAlertScheduler: RenewalAlertScheduler by lazy {
        WorkManagerRenewalAlertScheduler(
            context = appContext,
            database = database,
            preferencesRepository = userPreferencesRepository,
        )
    }
}
