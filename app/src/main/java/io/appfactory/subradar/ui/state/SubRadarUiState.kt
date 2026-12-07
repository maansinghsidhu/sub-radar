package io.appfactory.subradar.ui.state

import android.app.Activity
import android.content.Context
import androidx.annotation.StringRes
import io.appfactory.subradar.R
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.engine.SimulationScenario
import io.appfactory.subradar.domain.model.AnnualExpenseReport
import io.appfactory.subradar.domain.model.BillingCycle
import io.appfactory.subradar.domain.model.BurnRateSummary
import io.appfactory.subradar.domain.model.DarkModePreference
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.PaymentLogEntry
import io.appfactory.subradar.domain.model.PriceHikeSummary
import io.appfactory.subradar.domain.model.PriceHistoryEntry
import io.appfactory.subradar.domain.model.SavingsSimulationResult
import io.appfactory.subradar.domain.model.SeatAllocation
import io.appfactory.subradar.domain.model.SeatSplitBreakdown
import io.appfactory.subradar.domain.model.ServiceTemplate
import io.appfactory.subradar.domain.model.SubscriptionCategory
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import io.appfactory.subradar.domain.model.UserPreferences
import io.appfactory.subradar.platform.AccountState
import io.appfactory.subradar.platform.AppTier
import io.appfactory.subradar.platform.AuthCapabilities
import io.appfactory.subradar.platform.AuthProvider
import io.appfactory.subradar.platform.BillingCatalogState
import io.appfactory.subradar.platform.BillingPlanOption
import io.appfactory.subradar.platform.CloudSyncState
import io.appfactory.subradar.platform.EntitlementSource
import java.time.LocalDate

enum class SubRadarDestination(val route: String, val label: String, val testTag: String) {
    RADAR("radar", "Radar", "nav_radar"),
    BILLS("bills", "Bills", "nav_bills"),
    PRO_LAB("pro_lab", "Pro Lab", "nav_pro_lab"),
    SETTINGS("settings", "Settings", "nav_settings"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                RADAR -> R.string.nav_radar
                BILLS -> R.string.nav_bills
                PRO_LAB -> R.string.nav_pro_lab
                SETTINGS -> R.string.nav_settings
            }
}

enum class SubRadarModalScreen {
    AUTH,
    SUBSCRIPTION_PLANS,
}

enum class ProLabTab(val label: String, val testTag: String) {
    SAVINGS("Simulator", "pro_tab_simulator"),
    INFLATION("Price Hikes", "pro_tab_inflation"),
    SEATS("Seat Split", "pro_tab_seats"),
    VAULT("Reports & Vault", "pro_tab_reports"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SAVINGS -> R.string.pro_tab_simulator
                INFLATION -> R.string.pro_tab_inflation
                SEATS -> R.string.pro_tab_seats
                VAULT -> R.string.pro_tab_reports
            }
}

enum class BillsStatusFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    FREE_TRIAL("Trials"),
    PAUSED("Paused"),
    CANCELLED("Cancelled"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                ALL -> R.string.bills_filter_all
                ACTIVE -> R.string.bills_filter_active
                FREE_TRIAL -> R.string.bills_filter_trials
                PAUSED -> R.string.bills_filter_paused
                CANCELLED -> R.string.bills_filter_cancelled
            }
}

enum class RadarWindowFilter(val label: String) {
    ALL_UPCOMING("All Upcoming"),
    TRIALS_ONLY("Free Trials"),
    SEVEN_DAYS("Next 7 Days"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                ALL_UPCOMING -> R.string.radar_filter_all_upcoming
                TRIALS_ONLY -> R.string.radar_filter_trials_only
                SEVEN_DAYS -> R.string.radar_filter_seven_days
            }
}

data class PendingReauthChallenge(val provider: AuthProvider, val email: String, val message: String)

data class SubscriptionEditorDraft(
    val editingId: String? = null,
    val name: String = "",
    val amountText: String = "",
    val currencyCode: String = "USD",
    val category: SubscriptionCategory = SubscriptionCategory.STREAMING,
    val billingCycle: BillingCycle = BillingCycle.MONTHLY,
    val customIntervalDaysText: String = "30",
    val isFreeTrial: Boolean = false,
    val trialDaysFromTodayText: String = "7",
    val nextDueDaysFromTodayText: String = "7",
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val reminderDaysBefore: Int = 3,
    val annualDiscountAmountText: String = "",
    val sharedSeats: Int = 1,
    val cancellationChecklist: List<String> = emptyList(),
    val notes: String = "",
    val validationError: String? = null,
)

data class SubRadarUiState(
    val isLoading: Boolean = true,
    val preferences: UserPreferences = UserPreferences(),
    val appTier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val selectedBillingPlan: BillingPlanOption = BillingPlanOption.YEARLY,
    val billingCatalog: BillingCatalogState = BillingCatalogState(),
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val authCapabilities: AuthCapabilities = AuthCapabilities(isSignInSupported = false),
    val cloudSyncState: CloudSyncState = CloudSyncState(),
    val isAuthBusy: Boolean = false,
    val authErrorMessage: String? = null,
    val pendingReauthChallenge: PendingReauthChallenge? = null,
    val subscriptions: List<SubscriptionRecord> = emptyList(),
    val priceHistory: List<PriceHistoryEntry> = emptyList(),
    val paymentLogs: List<PaymentLogEntry> = emptyList(),
    val seatAllocations: List<SeatAllocation> = emptyList(),
    val fxRates: Map<String, FxRateEntry> = CurrencyNormalizer.defaultRateMap(),
    val burnRate: BurnRateSummary = emptyBurnRate(),
    val annualExpenseReport: AnnualExpenseReport = emptyAnnualReport(),
    val priceHikeSummaries: Map<String, PriceHikeSummary> = emptyMap(),
    val seatBreakdowns: Map<String, SeatSplitBreakdown> = emptyMap(),
    val simulationResult: SavingsSimulationResult = emptySimulation(),
    val simulationScenario: SimulationScenario = SimulationScenario(),
    val showAnnualBurnInHero: Boolean = false,
    val selectedCalendarEpochDay: Long? = null,
    val radarFilter: RadarWindowFilter = RadarWindowFilter.ALL_UPCOMING,
    val billsSearchQuery: String = "",
    val billsStatusFilter: BillsStatusFilter = BillsStatusFilter.ALL,
    val billsCategoryFilter: SubscriptionCategory? = null,
    val activeTab: SubRadarDestination = SubRadarDestination.RADAR,
    val activeModalScreen: SubRadarModalScreen? = null,
    val activeProTab: ProLabTab = ProLabTab.SAVINGS,
    val selectedSeatSubscriptionId: String? = null,
    val detailSubscriptionId: String? = null,
    val editorDraft: SubscriptionEditorDraft? = null,
    val lastVaultExportPreview: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

sealed interface SubRadarAction {
    data class SelectTab(val destination: SubRadarDestination) : SubRadarAction

    data class OpenModalScreen(val screen: SubRadarModalScreen?) : SubRadarAction

    data class SelectProTab(val tab: ProLabTab) : SubRadarAction

    data object ToggleBurnHeroPeriod : SubRadarAction

    data class SelectCalendarDay(val epochDay: Long?) : SubRadarAction

    data class SelectRadarFilter(val filter: RadarWindowFilter) : SubRadarAction

    data class UpdateBillsSearch(val query: String) : SubRadarAction

    data class SelectBillsStatusFilter(val filter: BillsStatusFilter) : SubRadarAction

    data class SelectBillsCategoryFilter(val category: SubscriptionCategory?) : SubRadarAction

    data class OpenDetail(val subscriptionId: String?) : SubRadarAction

    data class OpenEditor(val existing: SubscriptionRecord? = null, val startAsTrial: Boolean = false) : SubRadarAction

    data class ApplyTemplateToDraft(val template: ServiceTemplate) : SubRadarAction

    data class UpdateDraft(val draft: SubscriptionEditorDraft) : SubRadarAction

    data object CloseEditor : SubRadarAction

    data class SaveDraft(val priceChangeNote: String = "") : SubRadarAction

    data class MarkPaid(val subscriptionId: String) : SubRadarAction

    data class SnoozeSubscription(val subscriptionId: String, val days: Long = 1L) : SubRadarAction

    data class UpdateSubscriptionStatus(val subscriptionId: String, val newStatus: SubscriptionStatus) : SubRadarAction

    data class DeleteSubscription(val subscriptionId: String) : SubRadarAction

    data class ToggleSimulateCancel(val subscriptionId: String) : SubRadarAction

    data class ToggleSimulateAnnualSwitch(val subscriptionId: String) : SubRadarAction

    data class UpdateAssumedDiscount(val discountPercent: Double) : SubRadarAction

    data object ResetSimulation : SubRadarAction

    data class SelectSeatSubscription(val subscriptionId: String) : SubRadarAction

    data class AddSeatMember(val subscriptionId: String, val memberName: String, val seatCount: Int) : SubRadarAction

    data class ToggleSeatSettled(val allocation: SeatAllocation) : SubRadarAction

    data class DeleteSeatMember(val allocationId: String) : SubRadarAction

    data class SetPreviewTier(val tier: AppTier) : SubRadarAction

    data class SelectBillingPlan(val plan: BillingPlanOption) : SubRadarAction

    data class PurchasePlan(val plan: BillingPlanOption, val activity: Activity? = null) : SubRadarAction

    data object RestorePurchases : SubRadarAction

    data object RefreshEntitlements : SubRadarAction

    data class SetBaseCurrency(val currencyCode: String) : SubRadarAction

    data class UpdateFxRate(val currencyCode: String, val newUnitsPerUsd: Double) : SubRadarAction

    data object ResetFxRates : SubRadarAction

    data class SetDarkMode(val mode: DarkModePreference) : SubRadarAction

    data class SetDynamicColor(val enabled: Boolean) : SubRadarAction

    data class SetHapticsEnabled(val enabled: Boolean) : SubRadarAction

    data class SetNotificationsEnabled(val enabled: Boolean) : SubRadarAction

    data class SetDefaultReminderDays(val days: Int) : SubRadarAction

    data object TriggerAlertEvaluationNow : SubRadarAction

    data class EncryptVaultBackup(val password: String, val onReady: (String) -> Unit = {}) : SubRadarAction

    data class RestoreVaultBackup(val encryptedJson: String, val password: String) : SubRadarAction

    data object ResetDemoCatalog : SubRadarAction

    data object ClearAllSubscriptions : SubRadarAction

    data class ClearExportsCache(val context: Context) : SubRadarAction

    data class SignInWithGoogle(val activityContext: Context) : SubRadarAction

    data class SignInWithEmail(val email: String, val password: String) : SubRadarAction

    data class CreateAccountWithEmail(val displayName: String, val email: String, val password: String) : SubRadarAction

    data class SendPasswordReset(val email: String) : SubRadarAction

    data object SyncCloudNow : SubRadarAction

    data object SignOutAccount : SubRadarAction

    data object ConfirmDeleteAccount : SubRadarAction

    data class ReauthenticateWithGoogleAndDelete(val activityContext: Context) : SubRadarAction

    data class ReauthenticateWithEmailAndDelete(val password: String) : SubRadarAction

    data object DismissReauthChallenge : SubRadarAction

    data object ClearAuthError : SubRadarAction

    data class ShowStatus(val message: String) : SubRadarAction

    data object DismissMessages : SubRadarAction
}

private fun emptyBurnRate(): BurnRateSummary = BurnRateSummary(
    baseCurrencyCode = "USD",
    currentMonthlyBurn = 0.0,
    currentAnnualBurn = 0.0,
    trialPendingMonthlyIncrease = 0.0,
    projectedMonthlyWithTrials = 0.0,
    activePaidCount = 0,
    activeTrialCount = 0,
    pausedCount = 0,
    cancelledCount = 0,
    categoryBreakdown = emptyList(),
    upcoming30Days = emptyList(),
    upcoming7Days = emptyList(),
    urgentTrials = emptyList(),
    thirtyDayCalendar = emptyList(),
)

private fun emptyAnnualReport(): AnnualExpenseReport = AnnualExpenseReport(
    reportYear = LocalDate.now().year,
    baseCurrencyCode = "USD",
    generatedEpochDay = LocalDate.now().toEpochDay(),
    loggedAnnualTotal = 0.0,
    projectedAnnualCommitment = 0.0,
    totalPaymentsLogged = 0,
    activeSubscriptionsCount = 0,
    categoryTotals = emptyList(),
    paymentLogs = emptyList(),
)

private fun emptySimulation(): SavingsSimulationResult = SavingsSimulationResult(
    baseCurrencyCode = "USD",
    baselineMonthlyBurn = 0.0,
    baselineAnnualBurn = 0.0,
    simulatedMonthlyBurn = 0.0,
    simulatedAnnualBurn = 0.0,
    monthlySavings = 0.0,
    annualSavings = 0.0,
    savingsPercent = 0.0,
    switchCandidates = emptyList(),
)
