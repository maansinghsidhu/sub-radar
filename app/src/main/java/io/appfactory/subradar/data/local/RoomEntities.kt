package io.appfactory.subradar.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import io.appfactory.subradar.domain.model.BillingCycle
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.PaymentLogEntry
import io.appfactory.subradar.domain.model.PriceHistoryEntry
import io.appfactory.subradar.domain.model.SeatAllocation
import io.appfactory.subradar.domain.model.SubscriptionCategory
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val amount: Double,
    val currencyCode: String,
    val billingCycle: String,
    val customIntervalDays: Int?,
    val anchorEpochDay: Long,
    val nextRenewalEpochDay: Long,
    val status: String,
    val trialEndEpochDay: Long?,
    val reminderDaysBefore: Int,
    val autoRenew: Boolean,
    val cancellationUrl: String?,
    val cancellationChecklist: List<String>,
    val notes: String,
    val annualDiscountAmount: Double?,
    val sharedSeats: Int,
    val accentColorHex: Long?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "price_history",
    foreignKeys = [
        ForeignKey(
            entity = SubscriptionEntity::class,
            parentColumns = ["id"],
            childColumns = ["subscriptionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("subscriptionId")],
)
data class PriceHistoryEntity(
    @PrimaryKey val id: String,
    val subscriptionId: String,
    val previousAmount: Double,
    val newAmount: Double,
    val currencyCode: String,
    val effectiveEpochDay: Long,
    val note: String,
)

@Entity(
    tableName = "payment_logs",
    indices = [Index("subscriptionId"), Index("paidEpochDay")],
)
data class PaymentLogEntity(
    @PrimaryKey val id: String,
    val subscriptionId: String,
    val subscriptionName: String,
    val category: String,
    val amountPaid: Double,
    val currencyCode: String,
    val normalizedBaseAmount: Double,
    val baseCurrencyCode: String,
    val paidEpochDay: Long,
    val wasTrialConversion: Boolean,
    val note: String,
)

@Entity(
    tableName = "seat_allocations",
    foreignKeys = [
        ForeignKey(
            entity = SubscriptionEntity::class,
            parentColumns = ["id"],
            childColumns = ["subscriptionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("subscriptionId")],
)
data class SeatAllocationEntity(
    @PrimaryKey val id: String,
    val subscriptionId: String,
    val memberName: String,
    val seatCount: Int,
    val customSharePercent: Double?,
    val isSettledForCurrentCycle: Boolean,
    val lastSettledEpochDay: Long?,
    val contactNote: String,
)

@Entity(tableName = "fx_rates")
data class FxRateEntity(
    @PrimaryKey val currencyCode: String,
    val displayName: String,
    val symbol: String,
    val unitsPerUsd: Double,
    val isCustomOverride: Boolean,
    val updatedAtEpochMillis: Long,
)

class SubRadarTypeConverters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringList(value: List<String>): String = json.encodeToString(value)

    @TypeConverter
    fun toStringList(raw: String): List<String> = if (raw.isBlank()) {
        emptyList()
    } else {
        runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }
}

fun SubscriptionEntity.toDomain(): SubscriptionRecord = SubscriptionRecord(
    id = id,
    name = name,
    category = runCatching { SubscriptionCategory.valueOf(category) }
        .getOrDefault(SubscriptionCategory.FINANCE_OTHER),
    amount = amount,
    currencyCode = currencyCode,
    billingCycle = runCatching { BillingCycle.valueOf(billingCycle) }
        .getOrDefault(BillingCycle.MONTHLY),
    customIntervalDays = customIntervalDays,
    anchorEpochDay = anchorEpochDay,
    nextRenewalEpochDay = nextRenewalEpochDay,
    status = runCatching { SubscriptionStatus.valueOf(status) }
        .getOrDefault(SubscriptionStatus.ACTIVE),
    trialEndEpochDay = trialEndEpochDay,
    reminderDaysBefore = reminderDaysBefore,
    autoRenew = autoRenew,
    cancellationUrl = cancellationUrl,
    cancellationChecklist = cancellationChecklist,
    notes = notes,
    annualDiscountAmount = annualDiscountAmount,
    sharedSeats = sharedSeats,
    accentColorHex = accentColorHex,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
)

fun SubscriptionRecord.toEntity(): SubscriptionEntity = SubscriptionEntity(
    id = id,
    name = name,
    category = category.name,
    amount = amount,
    currencyCode = currencyCode,
    billingCycle = billingCycle.name,
    customIntervalDays = customIntervalDays,
    anchorEpochDay = anchorEpochDay,
    nextRenewalEpochDay = nextRenewalEpochDay,
    status = status.name,
    trialEndEpochDay = trialEndEpochDay,
    reminderDaysBefore = reminderDaysBefore,
    autoRenew = autoRenew,
    cancellationUrl = cancellationUrl,
    cancellationChecklist = cancellationChecklist,
    notes = notes,
    annualDiscountAmount = annualDiscountAmount,
    sharedSeats = sharedSeats,
    accentColorHex = accentColorHex,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
)

fun PriceHistoryEntity.toDomain(): PriceHistoryEntry = PriceHistoryEntry(
    id = id,
    subscriptionId = subscriptionId,
    previousAmount = previousAmount,
    newAmount = newAmount,
    currencyCode = currencyCode,
    effectiveEpochDay = effectiveEpochDay,
    note = note,
)

fun PriceHistoryEntry.toEntity(): PriceHistoryEntity = PriceHistoryEntity(
    id = id,
    subscriptionId = subscriptionId,
    previousAmount = previousAmount,
    newAmount = newAmount,
    currencyCode = currencyCode,
    effectiveEpochDay = effectiveEpochDay,
    note = note,
)

fun PaymentLogEntity.toDomain(): PaymentLogEntry = PaymentLogEntry(
    id = id,
    subscriptionId = subscriptionId,
    subscriptionName = subscriptionName,
    category = runCatching { SubscriptionCategory.valueOf(category) }
        .getOrDefault(SubscriptionCategory.FINANCE_OTHER),
    amountPaid = amountPaid,
    currencyCode = currencyCode,
    normalizedBaseAmount = normalizedBaseAmount,
    baseCurrencyCode = baseCurrencyCode,
    paidEpochDay = paidEpochDay,
    wasTrialConversion = wasTrialConversion,
    note = note,
)

fun PaymentLogEntry.toEntity(): PaymentLogEntity = PaymentLogEntity(
    id = id,
    subscriptionId = subscriptionId,
    subscriptionName = subscriptionName,
    category = category.name,
    amountPaid = amountPaid,
    currencyCode = currencyCode,
    normalizedBaseAmount = normalizedBaseAmount,
    baseCurrencyCode = baseCurrencyCode,
    paidEpochDay = paidEpochDay,
    wasTrialConversion = wasTrialConversion,
    note = note,
)

fun SeatAllocationEntity.toDomain(): SeatAllocation = SeatAllocation(
    id = id,
    subscriptionId = subscriptionId,
    memberName = memberName,
    seatCount = seatCount,
    customSharePercent = customSharePercent,
    isSettledForCurrentCycle = isSettledForCurrentCycle,
    lastSettledEpochDay = lastSettledEpochDay,
    contactNote = contactNote,
)

fun SeatAllocation.toEntity(): SeatAllocationEntity = SeatAllocationEntity(
    id = id,
    subscriptionId = subscriptionId,
    memberName = memberName,
    seatCount = seatCount,
    customSharePercent = customSharePercent,
    isSettledForCurrentCycle = isSettledForCurrentCycle,
    lastSettledEpochDay = lastSettledEpochDay,
    contactNote = contactNote,
)

fun FxRateEntity.toDomain(): FxRateEntry = FxRateEntry(
    currencyCode = currencyCode,
    displayName = displayName,
    symbol = symbol,
    unitsPerUsd = unitsPerUsd,
    isCustomOverride = isCustomOverride,
    updatedAtEpochMillis = updatedAtEpochMillis,
)

fun FxRateEntry.toEntity(): FxRateEntity = FxRateEntity(
    currencyCode = currencyCode,
    displayName = displayName,
    symbol = symbol,
    unitsPerUsd = unitsPerUsd,
    isCustomOverride = isCustomOverride,
    updatedAtEpochMillis = updatedAtEpochMillis,
)
