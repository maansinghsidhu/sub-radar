package io.appfactory.subradar.domain.model

import kotlinx.serialization.Serializable

data class CategorySpend(
    val category: SubscriptionCategory,
    val monthlyNormalized: Double,
    val annualNormalized: Double,
    val sharePercent: Double,
    val activeCount: Int,
)

data class UpcomingRenewalItem(
    val subscription: SubscriptionRecord,
    val dueEpochDay: Long,
    val daysRemaining: Long,
    val normalizedMonthlyBaseAmount: Double,
    val normalizedDueBaseAmount: Double,
    val isFreeTrialExpiry: Boolean,
    val isUrgentTrial: Boolean,
)

data class DailyRenewalBucket(
    val epochDay: Long,
    val items: List<UpcomingRenewalItem>,
    val totalDueBaseAmount: Double,
    val hasTrialExpiry: Boolean,
)

data class BurnRateSummary(
    val baseCurrencyCode: String,
    val currentMonthlyBurn: Double,
    val currentAnnualBurn: Double,
    val trialPendingMonthlyIncrease: Double,
    val projectedMonthlyWithTrials: Double,
    val activePaidCount: Int,
    val activeTrialCount: Int,
    val pausedCount: Int,
    val cancelledCount: Int,
    val categoryBreakdown: List<CategorySpend>,
    val upcoming30Days: List<UpcomingRenewalItem>,
    val upcoming7Days: List<UpcomingRenewalItem>,
    val urgentTrials: List<UpcomingRenewalItem>,
    val thirtyDayCalendar: List<DailyRenewalBucket>,
)

data class AnnualSwitchCandidate(
    val subscription: SubscriptionRecord,
    val currentAnnualBaseCost: Double,
    val estimatedAnnualPlanBaseCost: Double,
    val annualSavingsBase: Double,
    val savingsPercent: Double,
    val usesExplicitAnnualPrice: Boolean,
)

data class SavingsSimulationResult(
    val baseCurrencyCode: String,
    val baselineMonthlyBurn: Double,
    val baselineAnnualBurn: Double,
    val simulatedMonthlyBurn: Double,
    val simulatedAnnualBurn: Double,
    val monthlySavings: Double,
    val annualSavings: Double,
    val savingsPercent: Double,
    val switchCandidates: List<AnnualSwitchCandidate>,
)

data class PriceHikeSummary(
    val subscriptionId: String,
    val baselineAmount: Double,
    val currentAmount: Double,
    val currencyCode: String,
    val cumulativeInflationPercent: Double,
    val lastChangePercent: Double,
    val hikeCount: Int,
    val chronologicalHistory: List<PriceHistoryEntry>,
)

data class MemberShareDetail(
    val allocation: SeatAllocation,
    val sharePercent: Double,
    val cycleAmountBase: Double,
    val monthlyAmountBase: Double,
)

data class SeatSplitBreakdown(
    val subscriptionId: String,
    val baseCurrencyCode: String,
    val totalCycleBaseCost: Double,
    val totalMonthlyBaseCost: Double,
    val totalAllocatedSeats: Int,
    val ownerSeatsRemaining: Int,
    val ownerMonthlyShareBase: Double,
    val memberShares: List<MemberShareDetail>,
    val unsettledCycleBaseTotal: Double,
)

data class AlertTrigger(
    val subscriptionId: String,
    val subscriptionName: String,
    val dueEpochDay: Long,
    val daysUntilDue: Int,
    val amount: Double,
    val currencyCode: String,
    val isTrialAlert: Boolean,
    val cancellationChecklist: List<String>,
)

data class CategoryAnnualTotal(
    val category: SubscriptionCategory,
    val annualizedBaseSpend: Double,
    val loggedPaymentsBaseTotal: Double,
    val paymentCount: Int,
)

data class AnnualExpenseReport(
    val reportYear: Int,
    val baseCurrencyCode: String,
    val generatedEpochDay: Long,
    val loggedAnnualTotal: Double,
    val projectedAnnualCommitment: Double,
    val totalPaymentsLogged: Int,
    val activeSubscriptionsCount: Int,
    val categoryTotals: List<CategoryAnnualTotal>,
    val paymentLogs: List<PaymentLogEntry>,
)

@Serializable
data class SubRadarBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtEpochMillis: Long,
    val preferences: UserPreferences,
    val subscriptions: List<SubscriptionRecord>,
    val priceHistory: List<PriceHistoryEntry>,
    val paymentLogs: List<PaymentLogEntry>,
    val seatAllocations: List<SeatAllocation>,
    val fxRates: List<FxRateEntry>,
)

@Serializable
data class SubRadarEncryptedVault(
    val version: Int = 1,
    val kdf: String = "PBKDF2WithHmacSHA256",
    val iterations: Int,
    val saltBase64: String,
    val ivBase64: String,
    val ciphertextBase64: String,
)
