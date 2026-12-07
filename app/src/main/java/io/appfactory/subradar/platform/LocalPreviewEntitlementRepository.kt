package io.appfactory.subradar.platform

import android.app.Activity
import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.subradar.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

private val Context.entitlementDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "entitlements",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Local DataStore-backed EntitlementRepository for pre-Play-Console builds, tests, and FOSS builds.
 * Lets users and QA toggle between FREE and PRO_PREVIEW at runtime with zero billing dependency.
 */
class LocalPreviewEntitlementRepository(
    private val dataStore: DataStore<Preferences>,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : EntitlementRepository {
    constructor(
        context: Context,
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    ) : this(
        dataStore = context.entitlementDataStore,
        scope = scope,
    )

    private val tierKey = stringPreferencesKey("preview_tier")
    private val planKey = stringPreferencesKey("selected_plan")
    private val _tier = MutableStateFlow(AppTier.FREE)
    private val _source = MutableStateFlow(EntitlementSource.DEFAULT_FREE)
    private val _selectedPlan = MutableStateFlow(BillingPlanOption.YEARLY)
    private val _billingCatalog = MutableStateFlow(BillingCatalogState())

    override val tier: StateFlow<AppTier> = _tier.asStateFlow()
    override val source: StateFlow<EntitlementSource> = _source.asStateFlow()
    override val selectedPlan: StateFlow<BillingPlanOption> = _selectedPlan.asStateFlow()
    override val billingCatalog: StateFlow<BillingCatalogState> = _billingCatalog.asStateFlow()
    override val isBillingLive: Boolean = BuildConfig.BILLING_ENABLED

    init {
        scope.launch { refreshEntitlements() }
    }

    override suspend fun setPreviewTier(tier: AppTier) {
        dataStore.edit { prefs ->
            prefs[tierKey] = tier.name
        }
        applyTier(tier)
    }

    override suspend fun selectPlan(plan: BillingPlanOption) {
        _selectedPlan.value = plan
        runCatching {
            dataStore.edit { prefs ->
                prefs[planKey] = plan.name
            }
        }
    }

    override suspend fun purchaseOrPreviewUpgrade(plan: BillingPlanOption, activity: Activity?): Result<AppTier> {
        selectPlan(plan)
        if (BuildConfig.DEBUG) {
            setPreviewTier(AppTier.PRO)
            return Result.success(AppTier.PRO)
        }
        return Result.failure(
            IllegalStateException("Google Play Billing is not active in this build."),
        )
    }

    override suspend fun restorePurchases(): Result<AppTier> {
        refreshEntitlements()
        return Result.success(_tier.value)
    }

    override suspend fun refreshEntitlements() {
        val prefs =
            try {
                dataStore.data
                    .catch { err ->
                        if (err is IOException) {
                            emit(emptyPreferences())
                        } else {
                            throw err
                        }
                    }.first()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: IOException) {
                null
            } catch (_: CorruptionException) {
                null
            }
        val savedPlan = prefs?.get(planKey)
        if (savedPlan != null) {
            _selectedPlan.value =
                runCatching { BillingPlanOption.valueOf(savedPlan) }.getOrDefault(BillingPlanOption.YEARLY)
        }
        val savedTier = prefs?.get(tierKey)
        val parsed = runCatching { AppTier.valueOf(savedTier ?: AppTier.FREE.name) }.getOrDefault(AppTier.FREE)
        applyTier(parsed)
    }

    private fun applyTier(newTier: AppTier) {
        _tier.value = newTier
        _source.value =
            if (newTier == AppTier.PRO) {
                EntitlementSource.LOCAL_PREVIEW_UNLOCK
            } else {
                EntitlementSource.DEFAULT_FREE
            }
    }
}
