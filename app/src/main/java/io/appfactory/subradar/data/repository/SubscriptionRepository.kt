package io.appfactory.subradar.data.repository

import androidx.room.withTransaction
import io.appfactory.subradar.data.local.SubRadarDatabase
import io.appfactory.subradar.data.local.toDomain
import io.appfactory.subradar.data.local.toEntity
import io.appfactory.subradar.data.preferences.UserPreferencesRepository
import io.appfactory.subradar.data.seed.StarterCatalogData
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.engine.SubscriptionLifecycleOps
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.PaymentLogEntry
import io.appfactory.subradar.domain.model.PriceHistoryEntry
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import kotlin.math.abs

class SubscriptionRepository(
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

    val subscriptions: Flow<List<SubscriptionRecord>> =
        subscriptionDao.observeAll().map { list -> list.map { it.toDomain() } }

    val priceHistory: Flow<List<PriceHistoryEntry>> =
        priceHistoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    val paymentLogs: Flow<List<PaymentLogEntry>> =
        paymentLogDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun seedStarterDataIfNeeded() {
        val prefs = preferencesRepository.current()
        if (fxRateDao.getAll().isEmpty()) {
            fxRateDao.upsertAll(CurrencyNormalizer.defaultRates.map { it.toEntity() })
        }
        if (!prefs.starterDataSeeded && subscriptionDao.count() == 0) {
            seedStarterCatalog()
        }
    }

    suspend fun resetToStarterCatalog() {
        database.withTransaction {
            subscriptionDao.deleteAll()
            priceHistoryDao.deleteAll()
            paymentLogDao.deleteAll()
            seatAllocationDao.deleteAll()
            fxRateDao.deleteAll()
            fxRateDao.upsertAll(CurrencyNormalizer.defaultRates.map { it.toEntity() })
            seedStarterCatalog()
        }
    }

    suspend fun clearAllData() {
        database.withTransaction {
            subscriptionDao.deleteAll()
            priceHistoryDao.deleteAll()
            paymentLogDao.deleteAll()
            seatAllocationDao.deleteAll()
        }
        preferencesRepository.setStarterDataSeeded(true)
    }

    private suspend fun seedStarterCatalog() {
        val today = todayProvider()
        val nowMillis = clockMillisProvider()
        val bundle = StarterCatalogData.buildSeedBundle(today = today, nowMillis = nowMillis)
        database.withTransaction {
            subscriptionDao.upsertAll(bundle.subscriptions.map { it.toEntity() })
            priceHistoryDao.insertAll(bundle.priceHistory.map { it.toEntity() })
            paymentLogDao.insertAll(bundle.paymentLogs.map { it.toEntity() })
            seatAllocationDao.upsertAll(bundle.seatAllocations.map { it.toEntity() })
        }
        preferencesRepository.setStarterDataSeeded(true)
    }

    suspend fun saveSubscription(record: SubscriptionRecord, priceChangeNote: String = "Updated subscription price") {
        val nowMillis = clockMillisProvider()
        val today = todayProvider()
        val existing = subscriptionDao.getById(record.id)?.toDomain()
        val sanitizedRecord =
            record.copy(
                createdAtEpochMillis = existing?.createdAtEpochMillis
                    ?: record.createdAtEpochMillis.takeIf { it > 0L }
                    ?: nowMillis,
                updatedAtEpochMillis = nowMillis,
            )

        database.withTransaction {
            subscriptionDao.upsert(sanitizedRecord.toEntity())
            if (existing != null && abs(existing.amount - sanitizedRecord.amount) >= 0.01) {
                priceHistoryDao.insert(
                    PriceHistoryEntry(
                        id = "ph-${UUID.randomUUID()}",
                        subscriptionId = sanitizedRecord.id,
                        previousAmount = existing.amount,
                        newAmount = sanitizedRecord.amount,
                        currencyCode = sanitizedRecord.currencyCode,
                        effectiveEpochDay = today.toEpochDay(),
                        note = priceChangeNote,
                    ).toEntity(),
                )
            }
        }
    }

    suspend fun deleteSubscription(subscriptionId: String) {
        subscriptionDao.deleteById(subscriptionId)
    }

    suspend fun markPaidAndAdvance(subscriptionId: String, note: String = "Marked paid"): SubscriptionRecord? {
        val existing = subscriptionDao.getById(subscriptionId)?.toDomain() ?: return null
        val today = todayProvider()
        val nowMillis = clockMillisProvider()
        val prefs = preferencesRepository.current()
        val rateMap = currentRateMap()
        val normalizedBase =
            CurrencyNormalizer.convert(
                amount = existing.amount,
                fromCurrency = existing.currencyCode,
                toCurrency = prefs.baseCurrencyCode,
                rates = rateMap,
            )
        val wasTrial = existing.status == SubscriptionStatus.FREE_TRIAL
        val updated = SubscriptionLifecycleOps.advanceAfterPayment(existing, today, nowMillis)

        database.withTransaction {
            subscriptionDao.upsert(updated.toEntity())
            paymentLogDao.insert(
                PaymentLogEntry(
                    id = "pay-${UUID.randomUUID()}",
                    subscriptionId = existing.id,
                    subscriptionName = existing.name,
                    category = existing.category,
                    amountPaid = existing.amount,
                    currencyCode = existing.currencyCode,
                    normalizedBaseAmount = normalizedBase,
                    baseCurrencyCode = prefs.baseCurrencyCode,
                    paidEpochDay = today.toEpochDay(),
                    wasTrialConversion = wasTrial,
                    note = note,
                ).toEntity(),
            )
            seatAllocationDao.resetCycleSettlement(existing.id)
        }
        return updated
    }

    suspend fun snoozeSubscription(subscriptionId: String, days: Long = 1L): SubscriptionRecord? {
        val existing = subscriptionDao.getById(subscriptionId)?.toDomain() ?: return null
        val updated = SubscriptionLifecycleOps.snoozeDueDate(existing, days, clockMillisProvider())
        subscriptionDao.upsert(updated.toEntity())
        return updated
    }

    private suspend fun currentRateMap(): Map<String, FxRateEntry> {
        val merged = CurrencyNormalizer.defaultRateMap().toMutableMap()
        fxRateDao.getAll().forEach { merged[it.currencyCode] = it.toDomain() }
        return merged
    }
}
