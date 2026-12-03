package io.appfactory.subradar

import android.content.Context
import io.appfactory.subradar.data.local.SubRadarDatabase
import io.appfactory.subradar.data.preferences.UserPreferencesRepository
import io.appfactory.subradar.data.repository.HouseholdAndRatesRepository
import io.appfactory.subradar.data.repository.SubscriptionRepository
import io.appfactory.subradar.data.scheduler.RenewalAlertScheduler
import io.appfactory.subradar.data.scheduler.WorkManagerRenewalAlertScheduler
import io.appfactory.subradar.platform.AccountAuthRepository
import io.appfactory.subradar.platform.CloudSyncRepository
import io.appfactory.subradar.platform.EntitlementRepository
import io.appfactory.subradar.platform.InAppReviewHelper
import io.appfactory.subradar.platform.LocalPreviewEntitlementRepository
import io.appfactory.subradar.platform.PlatformAccountAuthRepository
import io.appfactory.subradar.platform.PlatformCloudSyncRepository
import io.appfactory.subradar.platform.PlatformInAppReviewHelper

/**
 * Lightweight manual dependency graph for SubRadar.
 */
class AppContainer(
    context: Context,
    databaseOverride: SubRadarDatabase? = null,
    preferencesOverride: UserPreferencesRepository? = null,
    entitlementOverride: EntitlementRepository? = null,
    authOverride: AccountAuthRepository? = null,
    cloudSyncOverride: CloudSyncRepository? = null,
) {
    val appContext: Context = context.applicationContext

    val database: SubRadarDatabase by lazy {
        databaseOverride ?: SubRadarDatabase.getInstance(appContext)
    }
    val userPreferencesRepository: UserPreferencesRepository by lazy {
        preferencesOverride ?: UserPreferencesRepository(appContext)
    }
    val entitlementRepository: EntitlementRepository by lazy {
        entitlementOverride ?: LocalPreviewEntitlementRepository(appContext)
    }
    val accountAuthRepository: AccountAuthRepository by lazy {
        authOverride ?: PlatformAccountAuthRepository(appContext)
    }
    val inAppReviewHelper: InAppReviewHelper by lazy {
        PlatformInAppReviewHelper()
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
    val cloudSyncRepository: CloudSyncRepository by lazy {
        cloudSyncOverride
            ?: PlatformCloudSyncRepository(
                context = appContext,
                householdAndRatesRepository = householdAndRatesRepository,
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
