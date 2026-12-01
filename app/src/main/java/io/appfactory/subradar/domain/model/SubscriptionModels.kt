package io.appfactory.subradar.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class BillingCycle(val label: String, val shortLabel: String) {
    WEEKLY("Weekly", "/wk"),
    BIWEEKLY("Biweekly", "/2wk"),
    MONTHLY("Monthly", "/mo"),
    QUARTERLY("Quarterly", "/qtr"),
    YEARLY("Yearly", "/yr"),
    CUSTOM_DAYS("Custom Days", "/cust"),
}

@Serializable
enum class SubscriptionCategory(val label: String, val accentHex: Long) {
    STREAMING("Streaming & Media", 0xFF2563EB),
    CLOUD_AI("Cloud & AI", 0xFF0EA5E9),
    PRODUCTIVITY("Productivity", 0xFF10B981),
    GAMING("Gaming", 0xFF8B5CF6),
    UTILITIES_BILLS("Utilities & Bills", 0xFFF59E0B),
    FITNESS_HEALTH("Fitness & Health", 0xFFEC4899),
    NEWS_LEARNING("News & Learning", 0xFF14B8A6),
    FINANCE_OTHER("Finance & Other", 0xFF64748B),
}

@Serializable
enum class SubscriptionStatus(val label: String) {
    ACTIVE("Active"),
    FREE_TRIAL("Free Trial"),
    PAUSED("Paused"),
    CANCELLED("Cancelled"),
}

@Serializable
data class SubscriptionRecord(
    val id: String,
    val name: String,
    val category: SubscriptionCategory,
    val amount: Double,
    val currencyCode: String,
    val billingCycle: BillingCycle,
    val customIntervalDays: Int? = null,
    val anchorEpochDay: Long,
    val nextRenewalEpochDay: Long,
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val trialEndEpochDay: Long? = null,
    val reminderDaysBefore: Int = 3,
    val autoRenew: Boolean = true,
    val cancellationUrl: String? = null,
    val cancellationChecklist: List<String> = emptyList(),
    val notes: String = "",
    val annualDiscountAmount: Double? = null,
    val sharedSeats: Int = 1,
    val accentColorHex: Long? = null,
    val createdAtEpochMillis: Long = 0L,
    val updatedAtEpochMillis: Long = 0L,
)

@Serializable
data class PriceHistoryEntry(
    val id: String,
    val subscriptionId: String,
    val previousAmount: Double,
    val newAmount: Double,
    val currencyCode: String,
    val effectiveEpochDay: Long,
    val note: String = "",
)

@Serializable
data class PaymentLogEntry(
    val id: String,
    val subscriptionId: String,
    val subscriptionName: String,
    val category: SubscriptionCategory,
    val amountPaid: Double,
    val currencyCode: String,
    val normalizedBaseAmount: Double,
    val baseCurrencyCode: String,
    val paidEpochDay: Long,
    val wasTrialConversion: Boolean = false,
    val note: String = "",
)

@Serializable
data class SeatAllocation(
    val id: String,
    val subscriptionId: String,
    val memberName: String,
    val seatCount: Int = 1,
    val customSharePercent: Double? = null,
    val isSettledForCurrentCycle: Boolean = false,
    val lastSettledEpochDay: Long? = null,
    val contactNote: String = "",
)

@Serializable
data class FxRateEntry(
    val currencyCode: String,
    val displayName: String,
    val symbol: String,
    val unitsPerUsd: Double,
    val isCustomOverride: Boolean = false,
    val updatedAtEpochMillis: Long = 0L,
)

@Serializable
data class ServiceTemplate(
    val id: String,
    val name: String,
    val category: SubscriptionCategory,
    val defaultAmount: Double,
    val defaultCurrencyCode: String = "USD",
    val defaultCycle: BillingCycle = BillingCycle.MONTHLY,
    val typicalAnnualAmount: Double? = null,
    val defaultSharedSeats: Int = 1,
    val cancellationUrl: String? = null,
    val cancellationChecklist: List<String> = emptyList(),
)

@Serializable
enum class DarkModePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

@Serializable
data class UserPreferences(
    val baseCurrencyCode: String = "USD",
    val dynamicColorEnabled: Boolean = false,
    val darkModePreference: DarkModePreference = DarkModePreference.SYSTEM,
    val defaultReminderDays: Int = 3,
    val notificationsEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val hapticsEnabled: Boolean = true,
    val starterDataSeeded: Boolean = false,
)
