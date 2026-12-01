package io.appfactory.subradar.data.repository

import androidx.room.withTransaction
import io.appfactory.subradar.data.local.SubRadarDatabase
import io.appfactory.subradar.data.local.toDomain
import io.appfactory.subradar.data.local.toEntity
import io.appfactory.subradar.data.preferences.UserPreferencesRepository
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.SeatAllocation
import io.appfactory.subradar.domain.model.SubRadarBackupPayload
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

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
        if (newUnitsPerUsd <= 0.0) return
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
        database.withTransaction {
            subscriptionDao.deleteAll()
            priceHistoryDao.deleteAll()
            paymentLogDao.deleteAll()
            seatAllocationDao.deleteAll()
            fxRateDao.deleteAll()

            val ratesToStore =
                if (payload.fxRates.isNotEmpty()) {
                    payload.fxRates
                } else {
                    CurrencyNormalizer.defaultRates
                }
            fxRateDao.upsertAll(ratesToStore.map { it.toEntity() })
            subscriptionDao.upsertAll(payload.subscriptions.map { it.toEntity() })
            priceHistoryDao.insertAll(payload.priceHistory.map { it.toEntity() })
            paymentLogDao.insertAll(payload.paymentLogs.map { it.toEntity() })
            seatAllocationDao.upsertAll(payload.seatAllocations.map { it.toEntity() })
        }
        preferencesRepository.applyRestoredPreferences(payload.preferences)
    }

    private suspend fun currentRateMap(): Map<String, FxRateEntry> {
        val merged = CurrencyNormalizer.defaultRateMap().toMutableMap()
        fxRateDao.getAll().forEach { merged[it.currencyCode] = it.toDomain() }
        return merged
    }
}
