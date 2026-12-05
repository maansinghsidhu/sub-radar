package io.appfactory.subradar.data.repository

import androidx.room.withTransaction
import io.appfactory.subradar.data.local.SubRadarDatabase
import io.appfactory.subradar.data.local.toDomain
import io.appfactory.subradar.data.local.toEntity
import io.appfactory.subradar.data.preferences.UserPreferencesRepository
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.PaymentLogEntry
import io.appfactory.subradar.domain.model.PriceHistoryEntry
import io.appfactory.subradar.domain.model.SeatAllocation
import io.appfactory.subradar.domain.model.SubRadarBackupPayload
import io.appfactory.subradar.domain.model.SubscriptionRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val MIN_VALID_EPOCH_DAY: Long = LocalDate.of(1970, 1, 1).toEpochDay()
private val MAX_VALID_EPOCH_DAY: Long = LocalDate.of(2200, 12, 31).toEpochDay()

private fun clampEpochDay(epochDay: Long): Long = epochDay.coerceIn(MIN_VALID_EPOCH_DAY, MAX_VALID_EPOCH_DAY)

private fun SubscriptionRecord.sanitized(): SubscriptionRecord = copy(
    amount = if (amount.isFinite() && amount >= 0.0) amount else 0.0,
    anchorEpochDay = clampEpochDay(anchorEpochDay),
    nextRenewalEpochDay = clampEpochDay(nextRenewalEpochDay),
    trialEndEpochDay = trialEndEpochDay?.let(::clampEpochDay),
    reminderDaysBefore = reminderDaysBefore.coerceIn(0, 30),
    sharedSeats = sharedSeats.coerceIn(1, 20),
    annualDiscountAmount = annualDiscountAmount?.takeIf { it.isFinite() && it > 0.0 },
)

private fun PriceHistoryEntry.sanitized(): PriceHistoryEntry = copy(
    previousAmount = if (previousAmount.isFinite() && previousAmount >= 0.0) previousAmount else 0.0,
    newAmount = if (newAmount.isFinite() && newAmount >= 0.0) newAmount else 0.0,
    effectiveEpochDay = clampEpochDay(effectiveEpochDay),
)

private fun PaymentLogEntry.sanitized(): PaymentLogEntry = copy(
    amountPaid = if (amountPaid.isFinite() && amountPaid >= 0.0) amountPaid else 0.0,
    normalizedBaseAmount =
    if (normalizedBaseAmount.isFinite() && normalizedBaseAmount >= 0.0) normalizedBaseAmount else 0.0,
    paidEpochDay = clampEpochDay(paidEpochDay),
)

private fun SeatAllocation.sanitized(): SeatAllocation = copy(
    seatCount = seatCount.coerceIn(1, 20),
    lastSettledEpochDay = lastSettledEpochDay?.let(::clampEpochDay),
)

/**
 * Manages shared-plan household seats, offline FX exchange rates, and vault backup payloads.
 */
class HouseholdAndRatesRepository(
    private val database: SubRadarDatabase,
    private val preferencesRepository: UserPreferencesRepository,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val clockMillisProvider: () -> Long = { System.currentTimeMillis() },
) {
    private val subscriptionDao = database.subscriptionDao()
    private val priceHistoryDao = database.priceHistoryDao()
    private val paymentLogDao = database.paymentLogDao()
    private val seatAllocationDao = database.seatAllocationDao()
    private val fxRateDao = database.fxRateDao()

    val seatAllocations: Flow<List<SeatAllocation>> =
        seatAllocationDao.observeAll().map { list -> list.map { it.toDomain() } }

    val fxRates: Flow<Map<String, FxRateEntry>> =
        fxRateDao.observeAll().map { stored ->
            val merged = CurrencyNormalizer.defaultRateMap().toMutableMap()
            stored.forEach { entity ->
                merged[entity.currencyCode] = entity.toDomain()
            }
            merged
        }

    suspend fun saveSeatAllocation(allocation: SeatAllocation) {
        seatAllocationDao.upsert(allocation.toEntity())
    }

    suspend fun toggleSeatSettled(allocation: SeatAllocation) {
        val nextSettled = !allocation.isSettledForCurrentCycle
        val updated =
            allocation.copy(
                isSettledForCurrentCycle = nextSettled,
                lastSettledEpochDay = if (nextSettled) todayProvider().toEpochDay() else allocation.lastSettledEpochDay,
            )
        seatAllocationDao.upsert(updated.toEntity())
    }

    suspend fun deleteSeatAllocation(allocationId: String) {
        seatAllocationDao.deleteById(allocationId)
    }

    suspend fun updateFxRate(currencyCode: String, newUnitsPerUsd: Double) {
        if (!newUnitsPerUsd.isFinite() || newUnitsPerUsd <= 0.0) return
        val existing =
            fxRateDao.getAll().firstOrNull { it.currencyCode == currencyCode }?.toDomain()
                ?: CurrencyNormalizer.defaultRateMap()[currencyCode]
                ?: return
        fxRateDao.upsert(
            existing.copy(
                unitsPerUsd = newUnitsPerUsd,
                isCustomOverride = true,
                updatedAtEpochMillis = clockMillisProvider(),
            ).toEntity(),
        )
    }

    suspend fun resetFxRatesToDefaults() {
        fxRateDao.deleteAll()
        fxRateDao.upsertAll(CurrencyNormalizer.defaultRates.map { it.toEntity() })
    }

    suspend fun exportBackupPayload(): SubRadarBackupPayload = SubRadarBackupPayload(
        exportedAtEpochMillis = clockMillisProvider(),
        preferences = preferencesRepository.current(),
        subscriptions = subscriptionDao.getAll().map { it.toDomain() },
        priceHistory = priceHistoryDao.getAll().map { it.toDomain() },
        paymentLogs = paymentLogDao.getAll().map { it.toDomain() },
        seatAllocations = seatAllocationDao.getAll().map { it.toDomain() },
        fxRates = currentRateMap().values.sortedBy { it.currencyCode },
    )

    suspend fun restoreBackupPayload(payload: SubRadarBackupPayload) {
        val sanitizedSubs = payload.subscriptions.map { it.sanitized() }
        val keptSubIds = sanitizedSubs.mapTo(HashSet()) { it.id }
        val sanitizedHistory =
            payload.priceHistory.filter { it.subscriptionId in keptSubIds }.map { it.sanitized() }
        val sanitizedLogs = payload.paymentLogs.map { it.sanitized() }
        val sanitizedSeats =
            payload.seatAllocations.filter { it.subscriptionId in keptSubIds }.map { it.sanitized() }
        val validRates =
            payload.fxRates.filter {
                it.currencyCode.isNotBlank() && it.unitsPerUsd.isFinite() && it.unitsPerUsd > 0.0
            }
        val ratesToStore = validRates.ifEmpty { CurrencyNormalizer.defaultRates }

        database.withTransaction {
            subscriptionDao.deleteAll()
            priceHistoryDao.deleteAll()
            paymentLogDao.deleteAll()
            seatAllocationDao.deleteAll()
            fxRateDao.deleteAll()

            fxRateDao.upsertAll(ratesToStore.map { it.toEntity() })
            subscriptionDao.upsertAll(sanitizedSubs.map { it.toEntity() })
            priceHistoryDao.insertAll(sanitizedHistory.map { it.toEntity() })
            paymentLogDao.insertAll(sanitizedLogs.map { it.toEntity() })
            seatAllocationDao.upsertAll(sanitizedSeats.map { it.toEntity() })
        }
        preferencesRepository.applyRestoredPreferences(payload.preferences)
    }

    suspend fun mergeRemoteBackupPayload(remote: SubRadarBackupPayload): Int {
        var importedOrUpdated = 0
        database.withTransaction {
            val localSubs = subscriptionDao.getAll().associateBy { it.id }
            val mergedSubs =
                remote.subscriptions
                    .filter { candidate ->
                        val existing = localSubs[candidate.id]
                        existing == null || candidate.updatedAtEpochMillis > existing.updatedAtEpochMillis
                    }.map { it.sanitized() }
            if (mergedSubs.isNotEmpty()) {
                subscriptionDao.upsertAll(mergedSubs.map { it.toEntity() })
                importedOrUpdated = mergedSubs.size
            }

            val allValidSubIds = (localSubs.keys + mergedSubs.map { it.id }).toHashSet()
            val existingHistoryIds = priceHistoryDao.getAll().mapTo(HashSet()) { it.id }
            val missingHistory =
                remote.priceHistory
                    .filter { it.id !in existingHistoryIds && it.subscriptionId in allValidSubIds }
                    .map { it.sanitized() }
            if (missingHistory.isNotEmpty()) {
                priceHistoryDao.insertAll(missingHistory.map { it.toEntity() })
            }

            val existingLogIds = paymentLogDao.getAll().mapTo(HashSet()) { it.id }
            val missingLogs = remote.paymentLogs.filter { it.id !in existingLogIds }.map { it.sanitized() }
            if (missingLogs.isNotEmpty()) {
                paymentLogDao.insertAll(missingLogs.map { it.toEntity() })
            }

            val existingSeatIds = seatAllocationDao.getAll().mapTo(HashSet()) { it.id }
            val missingSeats =
                remote.seatAllocations
                    .filter { it.id !in existingSeatIds && it.subscriptionId in allValidSubIds }
                    .map { it.sanitized() }
            if (missingSeats.isNotEmpty()) {
                seatAllocationDao.upsertAll(missingSeats.map { it.toEntity() })
            }

            val localRates = fxRateDao.getAll().associateBy { it.currencyCode }
            val newerCustomRates =
                remote.fxRates.filter { rate ->
                    rate.currencyCode.isNotBlank() &&
                        rate.isCustomOverride &&
                        rate.unitsPerUsd.isFinite() &&
                        rate.unitsPerUsd > 0.0 &&
                        rate.updatedAtEpochMillis > (localRates[rate.currencyCode]?.updatedAtEpochMillis ?: 0L)
                }
            if (newerCustomRates.isNotEmpty()) {
                fxRateDao.upsertAll(newerCustomRates.map { it.toEntity() })
            }
        }
        return importedOrUpdated
    }

    private suspend fun currentRateMap(): Map<String, FxRateEntry> {
        val merged = CurrencyNormalizer.defaultRateMap().toMutableMap()
        fxRateDao.getAll().forEach { merged[it.currencyCode] = it.toDomain() }
        return merged
    }
}
