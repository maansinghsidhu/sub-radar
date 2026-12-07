@file:Suppress("TooManyFunctions")

package io.appfactory.subradar.ui.state

import android.database.sqlite.SQLiteException
import androidx.datastore.core.CorruptionException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.subradar.AppContainer
import io.appfactory.subradar.R
import io.appfactory.subradar.domain.engine.AnnualReportInput
import io.appfactory.subradar.domain.engine.BackupReportFormatter
import io.appfactory.subradar.domain.engine.BurnRateAnalyzer
import io.appfactory.subradar.domain.engine.PriceHikeAnalyzer
import io.appfactory.subradar.domain.engine.RecurrenceEngine
import io.appfactory.subradar.domain.engine.SavingsSimulatorEngine
import io.appfactory.subradar.domain.engine.SeatSplitterEngine
import io.appfactory.subradar.domain.engine.SimulationScenario
import io.appfactory.subradar.domain.engine.VaultCryptoEngine
import io.appfactory.subradar.domain.engine.VaultDecryptionException
import io.appfactory.subradar.domain.engine.VaultErrorReason
import io.appfactory.subradar.domain.model.AlertTrigger
import io.appfactory.subradar.domain.model.AnnualExpenseReport
import io.appfactory.subradar.domain.model.BillingCycle
import io.appfactory.subradar.domain.model.BurnRateSummary
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.PaymentLogEntry
import io.appfactory.subradar.domain.model.PriceHikeSummary
import io.appfactory.subradar.domain.model.PriceHistoryEntry
import io.appfactory.subradar.domain.model.SeatAllocation
import io.appfactory.subradar.domain.model.SeatSplitBreakdown
import io.appfactory.subradar.domain.model.ServiceTemplate
import io.appfactory.subradar.domain.model.SubscriptionCategory
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import io.appfactory.subradar.domain.model.UserPreferences
import io.appfactory.subradar.platform.AccountState
import io.appfactory.subradar.platform.AppLocaleManager
import io.appfactory.subradar.platform.AppTier
import io.appfactory.subradar.platform.BillingCatalogState
import io.appfactory.subradar.platform.BillingPlanOption
import io.appfactory.subradar.platform.CloudSyncState
import io.appfactory.subradar.platform.EntitlementSource
import io.appfactory.subradar.platform.ExportManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

private data class PersistedBundle(
    val prefs: UserPreferences,
    val tier: AppTier,
    val source: EntitlementSource,
    val account: AccountState,
    val cloudSync: CloudSyncState,
    val subscriptions: List<SubscriptionRecord>,
    val priceHistory: List<PriceHistoryEntry>,
    val paymentLogs: List<PaymentLogEntry>,
    val seatAllocations: List<SeatAllocation>,
    val fxRates: Map<String, FxRateEntry>,
)

private data class AnalyzedBundle(
    val bundle: PersistedBundle,
    val burnRate: BurnRateSummary,
    val annualExpenseReport: AnnualExpenseReport,
    val priceHikeSummaries: Map<String, PriceHikeSummary>,
    val seatBreakdowns: Map<String, SeatSplitBreakdown>,
)

private data class LocalUiSlice(
    val activeTab: SubRadarDestination = SubRadarDestination.RADAR,
    val activeModalScreen: SubRadarModalScreen? = null,
    val activeProTab: ProLabTab = ProLabTab.SAVINGS,
    val showAnnualBurnInHero: Boolean = false,
    val selectedCalendarEpochDay: Long? = null,
    val radarFilter: RadarWindowFilter = RadarWindowFilter.ALL_UPCOMING,
    val billsSearchQuery: String = "",
    val billsStatusFilter: BillsStatusFilter = BillsStatusFilter.ALL,
    val billsCategoryFilter: SubscriptionCategory? = null,
    val simulationScenario: SimulationScenario = SimulationScenario(),
    val selectedSeatSubscriptionId: String? = null,
    val detailSubscriptionId: String? = null,
    val editorDraft: SubscriptionEditorDraft? = null,
    val lastVaultExportPreview: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class SubRadarViewModel(
    private val container: AppContainer,
    private val onWidgetRefresh: () -> Unit = {},
    private val onAlertsEvaluated: (List<AlertTrigger>) -> Unit = {},
) : ViewModel() {
    private val localUi = MutableStateFlow(LocalUiSlice())
    private val accountFlags = MutableStateFlow(AccountUiFlags())
    private val isSavingDraft = AtomicBoolean(false)
    private val inFlightMarkPaidIds = ConcurrentHashMap.newKeySet<String>()
    private val exceptionHandler =
        CoroutineExceptionHandler { _, throwable ->
            val loc = AppLocaleManager.localizedContext(container.appContext)
            localUi.update {
                it.copy(errorMessage = throwable.message ?: loc.getString(R.string.msg_err_unexpected))
            }
        }

    private val accountBundleFlow =
        combine(
            container.entitlementRepository.tier,
            container.entitlementRepository.source,
            container.accountAuthRepository.accountState,
            container.cloudSyncRepository.syncState,
        ) { tier, source, account, cloudSync ->
            listOf(tier, source, account, cloudSync)
        }

    private val coreBundleFlow =
        combine(
            container.userPreferencesRepository.preferences,
            accountBundleFlow,
            container.subscriptionRepository.subscriptions,
        ) { prefs, acctBundle, subs ->
            listOf(prefs, acctBundle[0], acctBundle[1], acctBundle[2], acctBundle[3], subs)
        }

    private val dataBundleFlow =
        combine(
            coreBundleFlow,
            container.subscriptionRepository.priceHistory,
            container.subscriptionRepository.paymentLogs,
            container.householdAndRatesRepository.seatAllocations,
            container.householdAndRatesRepository.fxRates,
        ) { core, history, logs, seats, rates ->
            @Suppress("UNCHECKED_CAST")
            PersistedBundle(
                prefs = core[0] as UserPreferences,
                tier = core[1] as AppTier,
                source = core[2] as EntitlementSource,
                account = core[3] as AccountState,
                cloudSync = core[4] as CloudSyncState,
                subscriptions = core[5] as List<SubscriptionRecord>,
                priceHistory = history,
                paymentLogs = logs,
                seatAllocations = seats,
                fxRates = rates,
            )
        }

    private val analyzedBundleFlow =
        dataBundleFlow
            .map { bundle -> analyzeBundle(bundle) }
            .flowOn(Dispatchers.Default)

    private val billingSliceFlow =
        combine(
            container.entitlementRepository.selectedPlan,
            container.entitlementRepository.billingCatalog,
        ) { plan, catalog ->
            plan to catalog
        }

    val uiState: StateFlow<SubRadarUiState> =
        combine(analyzedBundleFlow, localUi, accountFlags, billingSliceFlow) { analyzed, ui, acctFlags, billing ->
            buildUiState(analyzed, ui, acctFlags, billing.first, billing.second)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = SubRadarUiState(),
        )

    init {
        viewModelScope.launch(exceptionHandler) {
            @Suppress("TooGenericExceptionCaught")
            try {
                withContext(Dispatchers.IO) {
                    container.subscriptionRepository.seedStarterDataIfNeeded()
                    val prefs = container.userPreferencesRepository.current()
                    if (prefs.notificationsEnabled) {
                        container.renewalAlertScheduler.scheduleDailyChecks()
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: SQLiteException) {
                surfaceError(err)
            } catch (err: IOException) {
                surfaceError(err)
            } catch (err: CorruptionException) {
                surfaceError(err)
            } catch (err: Throwable) {
                surfaceError(err)
            }
        }
    }

    fun dispatch(action: SubRadarAction) {
        val handledLocally =
            LocalUiReducer.tryReduce(
                localUi = localUi,
                accountFlags = accountFlags,
                action = action,
                currentPrefs = uiState.value.preferences,
            )
        if (!handledLocally && acquireInFlightGuard(action)) {
            launchAsyncAction(action)
        }
    }

    private fun acquireInFlightGuard(action: SubRadarAction): Boolean = when (action) {
        is SubRadarAction.SaveDraft -> isSavingDraft.compareAndSet(false, true)
        is SubRadarAction.MarkPaid -> inFlightMarkPaidIds.add(action.subscriptionId)
        else -> true
    }

    private fun releaseInFlightGuard(action: SubRadarAction) {
        when (action) {
            is SubRadarAction.SaveDraft -> isSavingDraft.set(false)
            is SubRadarAction.MarkPaid -> inFlightMarkPaidIds.remove(action.subscriptionId)
            else -> Unit
        }
    }

    private fun launchAsyncAction(action: SubRadarAction) {
        val job =
            viewModelScope.launch(exceptionHandler) {
                @Suppress("TooGenericExceptionCaught")
                try {
                    AsyncActionHandler.handle(
                        action = action,
                        container = container,
                        localUi = localUi,
                        accountFlags = accountFlags,
                        currentSubscriptions = uiState.value.subscriptions,
                        onWidgetRefresh = onWidgetRefresh,
                        onAlertsEvaluated = onAlertsEvaluated,
                    )
                } catch (ce: CancellationException) {
                    throw ce
                } catch (err: SQLiteException) {
                    surfaceError(err)
                } catch (err: IOException) {
                    surfaceError(err)
                } catch (err: CorruptionException) {
                    surfaceError(err)
                } catch (err: Throwable) {
                    surfaceError(err)
                } finally {
                    releaseInFlightGuard(action)
                }
            }
        job.invokeOnCompletion { releaseInFlightGuard(action) }
    }

    private fun surfaceError(err: Throwable) {
        val loc = AppLocaleManager.localizedContext(container.appContext)
        localUi.update {
            it.copy(errorMessage = err.message ?: loc.getString(R.string.msg_err_unexpected))
        }
    }

    private fun analyzeBundle(bundle: PersistedBundle): AnalyzedBundle {
        val today = LocalDate.now()
        val baseCurrency = bundle.prefs.baseCurrencyCode
        val burn = BurnRateAnalyzer.analyze(bundle.subscriptions, baseCurrency, bundle.fxRates, today)
        val report =
            BackupReportFormatter.buildAnnualExpenseReport(
                AnnualReportInput(
                    year = today.year,
                    subscriptions = bundle.subscriptions,
                    paymentLogs = bundle.paymentLogs,
                    baseCurrencyCode = baseCurrency,
                    rates = bundle.fxRates,
                    today = today,
                ),
            )
        val priceHikes =
            bundle.subscriptions.associate { sub ->
                sub.id to PriceHikeAnalyzer.summarize(sub, bundle.priceHistory)
            }
        val seatBreakdowns =
            bundle.subscriptions.associate { sub ->
                sub.id to SeatSplitterEngine.calculate(sub, bundle.seatAllocations, baseCurrency, bundle.fxRates)
            }
        return AnalyzedBundle(
            bundle = bundle,
            burnRate = burn,
            annualExpenseReport = report,
            priceHikeSummaries = priceHikes,
            seatBreakdowns = seatBreakdowns,
        )
    }

    private fun buildUiState(
        analyzed: AnalyzedBundle,
        ui: LocalUiSlice,
        acctFlags: AccountUiFlags,
        selectedBillingPlan: BillingPlanOption,
        billingCatalog: BillingCatalogState,
    ): SubRadarUiState {
        val bundle = analyzed.bundle
        val baseCurrency = bundle.prefs.baseCurrencyCode
        val sharedSubs = bundle.subscriptions.filter { it.sharedSeats > 1 }
        val activeSeatSubId =
            ui.selectedSeatSubscriptionId?.takeIf { id -> bundle.subscriptions.any { it.id == id } }
                ?: sharedSubs.firstOrNull()?.id
                ?: bundle.subscriptions.firstOrNull()?.id

        val simulation =
            SavingsSimulatorEngine.simulate(
                subscriptions = bundle.subscriptions,
                scenario = ui.simulationScenario,
                baseCurrencyCode = baseCurrency,
                rates = bundle.fxRates,
            )

        return SubRadarUiState(
            isLoading = false,
            preferences = bundle.prefs,
            appTier = bundle.tier,
            entitlementSource = bundle.source,
            selectedBillingPlan = selectedBillingPlan,
            billingCatalog = billingCatalog,
            isBillingLive = container.entitlementRepository.isBillingLive,
            accountState = bundle.account,
            authCapabilities = container.accountAuthRepository.capabilities,
            cloudSyncState = bundle.cloudSync,
            isAuthBusy = acctFlags.isAuthBusy,
            authErrorMessage = acctFlags.authErrorMessage,
            pendingReauthChallenge = acctFlags.pendingReauthChallenge,
            subscriptions = bundle.subscriptions,
            priceHistory = bundle.priceHistory,
            paymentLogs = bundle.paymentLogs,
            seatAllocations = bundle.seatAllocations,
            fxRates = bundle.fxRates,
            burnRate = analyzed.burnRate,
            annualExpenseReport = analyzed.annualExpenseReport,
            priceHikeSummaries = analyzed.priceHikeSummaries,
            seatBreakdowns = analyzed.seatBreakdowns,
            simulationResult = simulation,
            simulationScenario = ui.simulationScenario,
            showAnnualBurnInHero = ui.showAnnualBurnInHero,
            selectedCalendarEpochDay = ui.selectedCalendarEpochDay,
            radarFilter = ui.radarFilter,
            billsSearchQuery = ui.billsSearchQuery,
            billsStatusFilter = ui.billsStatusFilter,
            billsCategoryFilter = ui.billsCategoryFilter,
            activeTab = ui.activeTab,
            activeModalScreen = ui.activeModalScreen,
            activeProTab = ui.activeProTab,
            selectedSeatSubscriptionId = activeSeatSubId,
            detailSubscriptionId = ui.detailSubscriptionId,
            editorDraft = ui.editorDraft,
            lastVaultExportPreview = ui.lastVaultExportPreview,
            statusMessage = ui.statusMessage,
            errorMessage = ui.errorMessage,
        )
    }

    companion object {
        fun factory(
            container: AppContainer,
            onWidgetRefresh: () -> Unit = {},
            onAlertsEvaluated: (List<AlertTrigger>) -> Unit = {},
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SubRadarViewModel(
                container = container,
                onWidgetRefresh = onWidgetRefresh,
                onAlertsEvaluated = onAlertsEvaluated,
            ) as T
        }
    }
}

private object LocalUiReducer {
    fun tryReduce(
        localUi: MutableStateFlow<LocalUiSlice>,
        accountFlags: MutableStateFlow<AccountUiFlags>,
        action: SubRadarAction,
        currentPrefs: UserPreferences,
    ): Boolean = reduceModalAndAuthFlags(localUi, accountFlags, action) ||
        reduceNavigationAndFilters(localUi, action) ||
        reduceEditorAndDetail(localUi, action, currentPrefs) ||
        reduceSimulatorAndSeats(localUi, action)

    private fun reduceModalAndAuthFlags(
        localUi: MutableStateFlow<LocalUiSlice>,
        accountFlags: MutableStateFlow<AccountUiFlags>,
        action: SubRadarAction,
    ): Boolean = when (action) {
        is SubRadarAction.OpenModalScreen -> {
            localUi.update { it.copy(activeModalScreen = action.screen) }
            if (action.screen == null) {
                accountFlags.update { it.copy(authErrorMessage = null) }
            }
            true
        }
        SubRadarAction.DismissReauthChallenge -> {
            accountFlags.update { it.copy(pendingReauthChallenge = null) }
            true
        }
        SubRadarAction.ClearAuthError -> {
            accountFlags.update { it.copy(authErrorMessage = null) }
            true
        }
        else -> false
    }

    private fun reduceNavigationAndFilters(localUi: MutableStateFlow<LocalUiSlice>, action: SubRadarAction): Boolean =
        when (action) {
            is SubRadarAction.SelectTab -> {
                localUi.update { it.copy(activeTab = action.destination) }
                true
            }
            is SubRadarAction.SelectProTab -> {
                localUi.update { it.copy(activeProTab = action.tab) }
                true
            }
            SubRadarAction.ToggleBurnHeroPeriod -> {
                localUi.update { it.copy(showAnnualBurnInHero = !it.showAnnualBurnInHero) }
                true
            }
            is SubRadarAction.SelectCalendarDay -> {
                localUi.update {
                    val nextDay = if (it.selectedCalendarEpochDay == action.epochDay) null else action.epochDay
                    it.copy(selectedCalendarEpochDay = nextDay)
                }
                true
            }
            is SubRadarAction.SelectRadarFilter -> {
                localUi.update { it.copy(radarFilter = action.filter) }
                true
            }
            is SubRadarAction.UpdateBillsSearch -> {
                localUi.update { it.copy(billsSearchQuery = action.query) }
                true
            }
            is SubRadarAction.SelectBillsStatusFilter -> {
                localUi.update { it.copy(billsStatusFilter = action.filter) }
                true
            }
            is SubRadarAction.SelectBillsCategoryFilter -> {
                localUi.update {
                    val nextCat = if (it.billsCategoryFilter == action.category) null else action.category
                    it.copy(billsCategoryFilter = nextCat)
                }
                true
            }
            else -> false
        }

    private fun reduceEditorAndDetail(
        localUi: MutableStateFlow<LocalUiSlice>,
        action: SubRadarAction,
        currentPrefs: UserPreferences,
    ): Boolean = when (action) {
        is SubRadarAction.OpenDetail -> {
            localUi.update { it.copy(detailSubscriptionId = action.subscriptionId) }
            true
        }
        is SubRadarAction.OpenEditor -> {
            localUi.update {
                it.copy(
                    editorDraft = DraftHelpers.buildDraft(action.existing, action.startAsTrial, currentPrefs),
                    errorMessage = null,
                )
            }
            true
        }
        is SubRadarAction.ApplyTemplateToDraft -> {
            localUi.update { state ->
                state.copy(
                    editorDraft =
                    DraftHelpers.applyTemplate(state.editorDraft, action.template)
                        .copy(validationError = null),
                )
            }
            true
        }
        is SubRadarAction.UpdateDraft -> {
            localUi.update { it.copy(editorDraft = action.draft.copy(validationError = null)) }
            true
        }
        SubRadarAction.CloseEditor -> {
            localUi.update { it.copy(editorDraft = null, errorMessage = null) }
            true
        }
        is SubRadarAction.ShowStatus -> {
            localUi.update { it.copy(statusMessage = action.message, errorMessage = null) }
            true
        }
        SubRadarAction.DismissMessages -> {
            localUi.update { it.copy(statusMessage = null, errorMessage = null) }
            true
        }
        else -> false
    }

    private fun reduceSimulatorAndSeats(localUi: MutableStateFlow<LocalUiSlice>, action: SubRadarAction): Boolean =
        when (action) {
            is SubRadarAction.ToggleSimulateCancel -> {
                localUi.update { state ->
                    val current = state.simulationScenario.cancelledIds
                    val next = toggleId(current, action.subscriptionId)
                    state.copy(simulationScenario = state.simulationScenario.copy(cancelledIds = next))
                }
                true
            }
            is SubRadarAction.ToggleSimulateAnnualSwitch -> {
                localUi.update { state ->
                    val current = state.simulationScenario.switchedToAnnualIds
                    val next = toggleId(current, action.subscriptionId)
                    state.copy(simulationScenario = state.simulationScenario.copy(switchedToAnnualIds = next))
                }
                true
            }
            is SubRadarAction.UpdateAssumedDiscount -> {
                localUi.update { state ->
                    state.copy(
                        simulationScenario =
                        state.simulationScenario.copy(
                            assumedAnnualDiscountPercent = action.discountPercent.coerceIn(5.0, 50.0),
                        ),
                    )
                }
                true
            }
            SubRadarAction.ResetSimulation -> {
                localUi.update { it.copy(simulationScenario = SimulationScenario()) }
                true
            }
            is SubRadarAction.SelectSeatSubscription -> {
                localUi.update { it.copy(selectedSeatSubscriptionId = action.subscriptionId) }
                true
            }
            else -> false
        }

    private fun toggleId(set: Set<String>, id: String): Set<String> = if (id in set) set - id else set + id
}

private object AsyncActionHandler {
    @Suppress("LongParameterList")
    suspend fun handle(
        action: SubRadarAction,
        container: AppContainer,
        localUi: MutableStateFlow<LocalUiSlice>,
        accountFlags: MutableStateFlow<AccountUiFlags>,
        currentSubscriptions: List<SubscriptionRecord>,
        onWidgetRefresh: () -> Unit,
        onAlertsEvaluated: (List<AlertTrigger>) -> Unit,
    ) {
        val handledSub =
            handleSubscriptionMutation(action, container, localUi, currentSubscriptions, onWidgetRefresh)
        if (!handledSub) {
            val handledPrefs = handlePreferencesAndRates(action, container, localUi, onWidgetRefresh)
            if (!handledPrefs) {
                val handledAccount =
                    AccountSyncActionHandler.handle(
                        action = action,
                        ctx = AccountActionContext(
                            container = container,
                            flags = accountFlags,
                            onCloseAuthModal = { localUi.update { it.copy(activeModalScreen = null) } },
                            onShowStatus = { msg ->
                                localUi.update { it.copy(statusMessage = msg, errorMessage = null) }
                            },
                            onShowError = { msg -> localUi.update { it.copy(errorMessage = msg) } },
                            onWidgetRefresh = onWidgetRefresh,
                        ),
                    )
                if (!handledAccount) {
                    handleBackupAlertsAndCache(action, container, localUi, onWidgetRefresh, onAlertsEvaluated)
                }
            }
        }
    }

    private suspend fun handleSubscriptionMutation(
        action: SubRadarAction,
        container: AppContainer,
        localUi: MutableStateFlow<LocalUiSlice>,
        currentSubscriptions: List<SubscriptionRecord>,
        onWidgetRefresh: () -> Unit,
    ): Boolean = when (action) {
        is SubRadarAction.SaveDraft -> {
            saveDraft(container, localUi, currentSubscriptions, action.priceChangeNote, onWidgetRefresh)
            true
        }
        is SubRadarAction.MarkPaid -> {
            val loc = AppLocaleManager.localizedContext(container.appContext)
            val updated =
                container.subscriptionRepository.markPaidAndAdvance(
                    subscriptionId = action.subscriptionId,
                    note = loc.getString(R.string.msg_default_marked_paid_note),
                )
            onWidgetRefresh()
            if (updated != null) {
                localUi.update {
                    it.copy(
                        detailSubscriptionId = null,
                        statusMessage = loc.getString(R.string.msg_logged_payment, updated.name),
                    )
                }
            }
            true
        }
        is SubRadarAction.SnoozeSubscription -> {
            val updated = container.subscriptionRepository.snoozeSubscription(action.subscriptionId, action.days)
            onWidgetRefresh()
            if (updated != null) {
                val loc = AppLocaleManager.localizedContext(container.appContext)
                localUi.update {
                    it.copy(
                        detailSubscriptionId = null,
                        statusMessage = loc.getString(R.string.msg_snoozed_24h, updated.name),
                    )
                }
            }
            true
        }
        is SubRadarAction.UpdateSubscriptionStatus -> {
            val existing = currentSubscriptions.firstOrNull { it.id == action.subscriptionId }
            if (existing != null) {
                container.subscriptionRepository.saveSubscription(existing.copy(status = action.newStatus))
                onWidgetRefresh()
                val loc = AppLocaleManager.localizedContext(container.appContext)
                val statusLabel = loc.getString(action.newStatus.labelRes)
                localUi.update {
                    it.copy(statusMessage = loc.getString(R.string.msg_status_marked, existing.name, statusLabel))
                }
            }
            true
        }
        is SubRadarAction.DeleteSubscription -> {
            container.subscriptionRepository.deleteSubscription(action.subscriptionId)
            onWidgetRefresh()
            val loc = AppLocaleManager.localizedContext(container.appContext)
            localUi.update {
                it.copy(
                    detailSubscriptionId = null,
                    statusMessage = loc.getString(R.string.msg_subscription_removed),
                )
            }
            true
        }
        is SubRadarAction.AddSeatMember -> {
            VaultAndSeatHelpers.addSeatMember(container, localUi, action)
            true
        }
        is SubRadarAction.ToggleSeatSettled -> {
            container.householdAndRatesRepository.toggleSeatSettled(action.allocation)
            true
        }
        is SubRadarAction.DeleteSeatMember -> {
            container.householdAndRatesRepository.deleteSeatAllocation(action.allocationId)
            true
        }
        else -> false
    }

    private suspend fun handlePreferencesAndRates(
        action: SubRadarAction,
        container: AppContainer,
        localUi: MutableStateFlow<LocalUiSlice>,
        onWidgetRefresh: () -> Unit,
    ): Boolean {
        if (handleEntitlementActions(action, container, localUi)) return true
        return when (action) {
            is SubRadarAction.SetBaseCurrency -> {
                container.userPreferencesRepository.setBaseCurrencyCode(action.currencyCode)
                onWidgetRefresh()
                true
            }
            is SubRadarAction.UpdateFxRate -> {
                container.householdAndRatesRepository.updateFxRate(action.currencyCode, action.newUnitsPerUsd)
                onWidgetRefresh()
                true
            }
            SubRadarAction.ResetFxRates -> {
                container.householdAndRatesRepository.resetFxRatesToDefaults()
                onWidgetRefresh()
                val loc = AppLocaleManager.localizedContext(container.appContext)
                localUi.update { it.copy(statusMessage = loc.getString(R.string.msg_fx_rates_reset)) }
                true
            }
            is SubRadarAction.SetDarkMode -> {
                container.userPreferencesRepository.setDarkModePreference(action.mode)
                true
            }
            is SubRadarAction.SetDynamicColor -> {
                container.userPreferencesRepository.setDynamicColorEnabled(action.enabled)
                true
            }
            is SubRadarAction.SetHapticsEnabled -> {
                container.userPreferencesRepository.setHapticsEnabled(action.enabled)
                true
            }
            else -> false
        }
    }

    private suspend fun handleEntitlementActions(
        action: SubRadarAction,
        container: AppContainer,
        localUi: MutableStateFlow<LocalUiSlice>,
    ): Boolean = when (action) {
        is SubRadarAction.SetPreviewTier -> {
            container.entitlementRepository.setPreviewTier(action.tier)
            val loc = AppLocaleManager.localizedContext(container.appContext)
            localUi.update {
                val label =
                    if (action.tier == AppTier.PRO) {
                        loc.getString(R.string.msg_pro_preview_enabled)
                    } else {
                        loc.getString(R.string.msg_switched_to_free)
                    }
                it.copy(statusMessage = label)
            }
            true
        }
        is SubRadarAction.SelectBillingPlan -> {
            container.entitlementRepository.selectPlan(action.plan)
            true
        }
        is SubRadarAction.PurchasePlan -> {
            val result = container.entitlementRepository.purchaseOrPreviewUpgrade(action.plan, action.activity)
            val loc = AppLocaleManager.localizedContext(container.appContext)
            result.fold(
                onSuccess = { tier ->
                    if (tier == AppTier.PRO) {
                        val msgRes =
                            if (container.entitlementRepository.isBillingLive) {
                                R.string.sub_pro_unlocked
                            } else {
                                R.string.msg_pro_preview_enabled
                            }
                        localUi.update { it.copy(statusMessage = loc.getString(msgRes)) }
                    }
                },
                onFailure = { err ->
                    localUi.update {
                        it.copy(errorMessage = err.message ?: loc.getString(R.string.msg_err_unexpected))
                    }
                },
            )
            true
        }
        SubRadarAction.RestorePurchases -> {
            val result = container.entitlementRepository.restorePurchases()
            val loc = AppLocaleManager.localizedContext(container.appContext)
            result.fold(
                onSuccess = { tier ->
                    val tierLabel =
                        if (tier == AppTier.PRO) {
                            loc.getString(R.string.msg_tier_pro)
                        } else {
                            loc.getString(R.string.msg_tier_free)
                        }
                    localUi.update {
                        it.copy(statusMessage = loc.getString(R.string.msg_purchases_checked, tierLabel))
                    }
                },
                onFailure = { err ->
                    localUi.update {
                        it.copy(errorMessage = err.message ?: loc.getString(R.string.msg_err_unexpected))
                    }
                },
            )
            true
        }
        SubRadarAction.RefreshEntitlements -> {
            container.entitlementRepository.refreshEntitlements()
            val loc = AppLocaleManager.localizedContext(container.appContext)
            val tierLabel =
                if (container.entitlementRepository.tier.value == AppTier.PRO) {
                    loc.getString(R.string.msg_tier_pro)
                } else {
                    loc.getString(R.string.msg_tier_free)
                }
            localUi.update { it.copy(statusMessage = loc.getString(R.string.msg_purchases_checked, tierLabel)) }
            true
        }
        else -> false
    }

    private suspend fun handleBackupAlertsAndCache(
        action: SubRadarAction,
        container: AppContainer,
        localUi: MutableStateFlow<LocalUiSlice>,
        onWidgetRefresh: () -> Unit,
        onAlertsEvaluated: (List<AlertTrigger>) -> Unit,
    ) {
        when (action) {
            is SubRadarAction.SetNotificationsEnabled -> {
                container.userPreferencesRepository.setNotificationsEnabled(action.enabled)
                if (action.enabled) {
                    container.renewalAlertScheduler.scheduleDailyChecks()
                } else {
                    container.renewalAlertScheduler.cancelScheduledChecks()
                }
            }
            is SubRadarAction.SetDefaultReminderDays ->
                container.userPreferencesRepository.setDefaultReminderDays(action.days)
            SubRadarAction.TriggerAlertEvaluationNow -> {
                val alerts = container.renewalAlertScheduler.evaluateDueAlertsNow()
                onAlertsEvaluated(alerts)
                val loc = AppLocaleManager.localizedContext(container.appContext)
                localUi.update {
                    it.copy(statusMessage = loc.getString(R.string.msg_alerts_evaluated, alerts.size))
                }
            }
            is SubRadarAction.EncryptVaultBackup ->
                VaultAndSeatHelpers.encryptVault(container, localUi, action.password, action.onReady)
            is SubRadarAction.RestoreVaultBackup ->
                VaultAndSeatHelpers.restoreVault(
                    container = container,
                    localUi = localUi,
                    encryptedJson = action.encryptedJson,
                    password = action.password,
                    onWidgetRefresh = onWidgetRefresh,
                )
            SubRadarAction.ResetDemoCatalog -> {
                container.subscriptionRepository.resetToStarterCatalog()
                onWidgetRefresh()
                val loc = AppLocaleManager.localizedContext(container.appContext)
                localUi.update { it.copy(statusMessage = loc.getString(R.string.msg_starter_restored)) }
            }
            SubRadarAction.ClearAllSubscriptions -> {
                container.subscriptionRepository.clearAllData()
                onWidgetRefresh()
                val loc = AppLocaleManager.localizedContext(container.appContext)
                localUi.update { it.copy(statusMessage = loc.getString(R.string.msg_all_subs_cleared)) }
            }
            is SubRadarAction.ClearExportsCache -> {
                val removed = withContext(Dispatchers.IO) { ExportManager.clearExportsCache(action.context) }
                val loc = AppLocaleManager.localizedContext(container.appContext)
                val msg =
                    if (removed > 0) {
                        loc.getString(R.string.msg_cleared_cache_count, removed)
                    } else {
                        loc.getString(R.string.msg_cache_already_clean)
                    }
                localUi.update { it.copy(statusMessage = msg) }
            }
            else -> Unit
        }
    }

    private suspend fun saveDraft(
        container: AppContainer,
        localUi: MutableStateFlow<LocalUiSlice>,
        currentSubscriptions: List<SubscriptionRecord>,
        priceChangeNote: String,
        onWidgetRefresh: () -> Unit,
    ) {
        val draft = localUi.value.editorDraft ?: return
        val record = DraftHelpers.toSubscriptionRecord(draft, currentSubscriptions)
        val loc = AppLocaleManager.localizedContext(container.appContext)
        if (record == null) {
            localUi.update {
                it.copy(
                    editorDraft = draft.copy(validationError = loc.getString(R.string.msg_err_invalid_sub_draft)),
                )
            }
            return
        }
        val resolvedNote = priceChangeNote.ifBlank { loc.getString(R.string.msg_default_price_change_note) }
        container.subscriptionRepository.saveSubscription(record, resolvedNote)
        onWidgetRefresh()
        localUi.update {
            it.copy(
                editorDraft = null,
                statusMessage = loc.getString(R.string.msg_saved_sub, record.name),
                errorMessage = null,
            )
        }
    }
}

private object DraftHelpers {
    fun buildDraft(
        existing: SubscriptionRecord?,
        startAsTrial: Boolean,
        prefs: UserPreferences,
    ): SubscriptionEditorDraft {
        if (existing == null) {
            return SubscriptionEditorDraft(
                currencyCode = prefs.baseCurrencyCode,
                isFreeTrial = startAsTrial,
                status = if (startAsTrial) SubscriptionStatus.FREE_TRIAL else SubscriptionStatus.ACTIVE,
                reminderDaysBefore = prefs.defaultReminderDays,
                trialDaysFromTodayText = "7",
                nextDueDaysFromTodayText = "30",
            )
        }
        val today = LocalDate.now()
        val dueEpoch = existing.trialEndEpochDay ?: existing.nextRenewalEpochDay
        val offsetDays = ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(dueEpoch)).coerceAtLeast(0L)
        return SubscriptionEditorDraft(
            editingId = existing.id,
            name = existing.name,
            amountText = existing.amount.toString(),
            currencyCode = existing.currencyCode,
            category = existing.category,
            billingCycle = existing.billingCycle,
            customIntervalDaysText = (existing.customIntervalDays ?: 30).toString(),
            isFreeTrial = existing.status == SubscriptionStatus.FREE_TRIAL,
            trialDaysFromTodayText = offsetDays.toString(),
            nextDueDaysFromTodayText = offsetDays.toString(),
            status = existing.status,
            reminderDaysBefore = existing.reminderDaysBefore,
            annualDiscountAmountText = existing.annualDiscountAmount?.toString().orEmpty(),
            sharedSeats = existing.sharedSeats,
            cancellationChecklist = existing.cancellationChecklist,
            notes = existing.notes,
        )
    }

    fun applyTemplate(current: SubscriptionEditorDraft?, template: ServiceTemplate): SubscriptionEditorDraft {
        val base = current ?: SubscriptionEditorDraft()
        return base.copy(
            name = template.name,
            amountText = template.defaultAmount.toString(),
            currencyCode = template.defaultCurrencyCode,
            category = template.category,
            billingCycle = template.defaultCycle,
            annualDiscountAmountText = template.typicalAnnualAmount?.toString().orEmpty(),
            sharedSeats = template.defaultSharedSeats,
            cancellationChecklist = template.cancellationChecklist,
        )
    }

    fun toSubscriptionRecord(
        draft: SubscriptionEditorDraft,
        currentSubscriptions: List<SubscriptionRecord>,
    ): SubscriptionRecord? {
        val name = draft.name.trim()
        val amount =
            draft.amountText.trim().toDoubleOrNull()?.takeIf {
                it.isFinite() && it > 0.0 && it <= 1_000_000_000.0
            }
        if (name.isEmpty() || amount == null) return null

        val dueDate = computeDueDate(draft)
        val existing = draft.editingId?.let { id -> currentSubscriptions.firstOrNull { it.id == id } }
        val anchorDate = existing?.let { LocalDate.ofEpochDay(it.anchorEpochDay) } ?: dueDate
        return SubscriptionRecord(
            id = existing?.id ?: "sub-${UUID.randomUUID()}",
            name = name,
            category = draft.category,
            amount = RecurrenceEngine.roundCurrency(amount),
            currencyCode = draft.currencyCode.uppercase(),
            billingCycle = draft.billingCycle,
            customIntervalDays = parseCustomDays(draft),
            anchorEpochDay = anchorDate.toEpochDay(),
            nextRenewalEpochDay = dueDate.toEpochDay(),
            status =
            if (draft.isFreeTrial) {
                SubscriptionStatus.FREE_TRIAL
            } else if (draft.status == SubscriptionStatus.FREE_TRIAL) {
                SubscriptionStatus.ACTIVE
            } else {
                draft.status
            },
            trialEndEpochDay = if (draft.isFreeTrial) dueDate.toEpochDay() else null,
            reminderDaysBefore = draft.reminderDaysBefore.coerceIn(0, 30),
            annualDiscountAmount = draft.annualDiscountAmountText.trim().toDoubleOrNull()?.takeIf { it > 0.0 },
            sharedSeats = draft.sharedSeats.coerceIn(1, 20),
            cancellationChecklist = draft.cancellationChecklist.filter { it.isNotBlank() },
            notes = draft.notes.trim(),
        )
    }

    private fun computeDueDate(draft: SubscriptionEditorDraft): LocalDate {
        val today = LocalDate.now()
        val rawOffset =
            if (draft.isFreeTrial) {
                draft.trialDaysFromTodayText.trim().toLongOrNull() ?: 7L
            } else {
                draft.nextDueDaysFromTodayText.trim().toLongOrNull() ?: 7L
            }
        return today.plusDays(rawOffset.coerceIn(0L, 3650L))
    }

    private fun parseCustomDays(draft: SubscriptionEditorDraft): Int? =
        if (draft.billingCycle == BillingCycle.CUSTOM_DAYS) {
            (draft.customIntervalDaysText.trim().toIntOrNull() ?: 30).coerceIn(1, 3650)
        } else {
            null
        }
}

private object VaultAndSeatHelpers {
    suspend fun addSeatMember(
        container: AppContainer,
        localUi: MutableStateFlow<LocalUiSlice>,
        action: SubRadarAction.AddSeatMember,
    ) {
        val trimmed = action.memberName.trim()
        val loc = AppLocaleManager.localizedContext(container.appContext)
        if (trimmed.isEmpty()) {
            localUi.update { it.copy(errorMessage = loc.getString(R.string.msg_err_empty_seat_member)) }
            return
        }
        container.householdAndRatesRepository.saveSeatAllocation(
            SeatAllocation(
                id = "seat-${UUID.randomUUID()}",
                subscriptionId = action.subscriptionId,
                memberName = trimmed,
                seatCount = action.seatCount.coerceIn(1, 10),
            ),
        )
        localUi.update { it.copy(statusMessage = loc.getString(R.string.msg_added_seat_member, trimmed)) }
    }

    suspend fun encryptVault(
        container: AppContainer,
        localUi: MutableStateFlow<LocalUiSlice>,
        password: String,
        onReady: (String) -> Unit,
    ) {
        val loc = AppLocaleManager.localizedContext(container.appContext)
        if (password.length < 6) {
            localUi.update { it.copy(errorMessage = loc.getString(R.string.msg_err_vault_short_password)) }
            return
        }
        @Suppress("TooGenericExceptionCaught")
        try {
            val payload = withContext(Dispatchers.IO) { container.householdAndRatesRepository.exportBackupPayload() }
            val encrypted = withContext(Dispatchers.Default) { VaultCryptoEngine.encrypt(payload, password) }
            localUi.update {
                it.copy(
                    lastVaultExportPreview = encrypted,
                    statusMessage = loc.getString(R.string.msg_vault_created),
                    errorMessage = null,
                )
            }
            onReady(encrypted)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: Throwable) {
            localUi.update { it.copy(errorMessage = err.message ?: loc.getString(R.string.msg_err_vault_encrypt)) }
        }
    }

    suspend fun restoreVault(
        container: AppContainer,
        localUi: MutableStateFlow<LocalUiSlice>,
        encryptedJson: String,
        password: String,
        onWidgetRefresh: () -> Unit,
    ) {
        val loc = AppLocaleManager.localizedContext(container.appContext)
        try {
            val payload =
                withContext(Dispatchers.Default) {
                    VaultCryptoEngine.decrypt(encryptedJson.trim(), password)
                }
            withContext(Dispatchers.IO) {
                container.householdAndRatesRepository.restoreBackupPayload(payload)
            }
            onWidgetRefresh()
            localUi.update {
                it.copy(
                    statusMessage = loc.getString(R.string.msg_vault_restored, payload.subscriptions.size),
                    errorMessage = null,
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: VaultDecryptionException) {
            val msgRes =
                when (err.reason) {
                    VaultErrorReason.EMPTY_PASSWORD -> R.string.msg_err_vault_empty_password
                    VaultErrorReason.WRONG_PASSWORD_OR_TAMPERED -> R.string.msg_err_vault_wrong_password
                    VaultErrorReason.TOO_LARGE -> R.string.msg_err_vault_too_large
                    VaultErrorReason.CORRUPT_FILE -> R.string.msg_err_vault_decrypt
                }
            localUi.update { it.copy(errorMessage = loc.getString(msgRes)) }
        } catch (err: SQLiteException) {
            localUi.update { it.copy(errorMessage = err.message ?: loc.getString(R.string.msg_err_vault_decrypt)) }
        } catch (err: IOException) {
            localUi.update { it.copy(errorMessage = err.message ?: loc.getString(R.string.msg_err_vault_decrypt)) }
        }
    }
}
