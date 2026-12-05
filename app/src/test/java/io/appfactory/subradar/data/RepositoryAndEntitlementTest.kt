package io.appfactory.subradar.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.subradar.data.local.SubRadarDatabase
import io.appfactory.subradar.data.preferences.UserPreferencesRepository
import io.appfactory.subradar.data.repository.HouseholdAndRatesRepository
import io.appfactory.subradar.data.repository.SubscriptionRepository
import io.appfactory.subradar.domain.engine.VaultCryptoEngine
import io.appfactory.subradar.domain.model.BillingCycle
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.PriceHistoryEntry
import io.appfactory.subradar.domain.model.SeatAllocation
import io.appfactory.subradar.domain.model.SubRadarBackupPayload
import io.appfactory.subradar.domain.model.SubscriptionCategory
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import io.appfactory.subradar.domain.model.UserPreferences
import io.appfactory.subradar.platform.AppTier
import io.appfactory.subradar.platform.EntitlementSource
import io.appfactory.subradar.platform.LocalPreviewEntitlementRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class RepositoryAndEntitlementTest {
    private lateinit var database: SubRadarDatabase
    private lateinit var testScope: CoroutineScope
    private lateinit var tempDir: File
    private lateinit var prefsRepository: UserPreferencesRepository
    private lateinit var entitlementRepository: LocalPreviewEntitlementRepository
    private lateinit var repository: SubscriptionRepository
    private lateinit var householdAndRatesRepository: HouseholdAndRatesRepository
    private val fixedToday = LocalDate.of(2026, 6, 1)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database =
            Room
                .inMemoryDatabaseBuilder(context, SubRadarDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        tempDir = Files.createTempDirectory("subradar-test-ds").toFile()

        val prefsDataStore =
            PreferenceDataStoreFactory.create(scope = testScope) {
                File(tempDir, "user_prefs.preferences_pb")
            }
        val entitlementDataStore =
            PreferenceDataStoreFactory.create(scope = testScope) {
                File(tempDir, "entitlements.preferences_pb")
            }

        prefsRepository = UserPreferencesRepository(prefsDataStore)
        entitlementRepository = LocalPreviewEntitlementRepository(entitlementDataStore, testScope)
        repository =
            SubscriptionRepository(
                database = database,
                preferencesRepository = prefsRepository,
                todayProvider = { fixedToday },
                clockMillisProvider = { 1_750_000_000_000L },
            )
        householdAndRatesRepository =
            HouseholdAndRatesRepository(
                database = database,
                preferencesRepository = prefsRepository,
                todayProvider = { fixedToday },
                clockMillisProvider = { 1_750_000_000_000L },
            )
    }

    @After
    fun tearDown() {
        database.close()
        testScope.coroutineContext[Job]?.cancel()
        testScope.cancel()
        tempDir.deleteRecursively()
    }

    @Test
    fun entitlementRepository_togglesAndPersistsPreviewTier() = runBlocking {
        entitlementRepository.refreshEntitlements()
        assertEquals(AppTier.FREE, entitlementRepository.tier.value)
        assertEquals(EntitlementSource.DEFAULT_FREE, entitlementRepository.source.value)

        entitlementRepository.setPreviewTier(AppTier.PRO)
        assertEquals(AppTier.PRO, entitlementRepository.tier.value)
        assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, entitlementRepository.source.value)

        entitlementRepository.setPreviewTier(AppTier.FREE)
        assertEquals(AppTier.FREE, entitlementRepository.tier.value)
    }

    @Test
    fun subscriptionRepository_seedsTracksPriceHikesMarksPaidAndRestoresVault() = runBlocking {
        repository.seedStarterDataIfNeeded()
        val seeded = repository.subscriptions.first()
        assertTrue(seeded.size >= 8)

        // Updating price records an automatic PriceHistoryEntry
        val target = seeded.first { it.id == "sub-icloud" }
        repository.saveSubscription(
            target.copy(amount = 11.99),
            priceChangeNote = "Storage tier adjustment",
        )
        val histories = repository.priceHistory.first().filter { it.subscriptionId == target.id }
        assertEquals(1, histories.size)
        assertEquals(9.99, histories.single().previousAmount, 0.01)
        assertEquals(11.99, histories.single().newAmount, 0.01)

        // Marking a trial paid converts it to ACTIVE and creates a payment log
        val trial = seeded.first { it.id == "sub-figma-trial" }
        val advanced = repository.markPaidAndAdvance(trial.id)
        assertNotNull(advanced)
        assertEquals(SubscriptionStatus.ACTIVE, advanced!!.status)
        assertTrue(advanced.nextRenewalEpochDay > trial.nextRenewalEpochDay)
        assertTrue(repository.paymentLogs.first().any { it.subscriptionId == trial.id && it.wasTrialConversion })

        // Encrypted vault round-trip after clearing DB
        val payload = householdAndRatesRepository.exportBackupPayload()
        val vaultJson = VaultCryptoEngine.encrypt(payload, "vault-secret-123", iterations = 10_000)
        repository.clearAllData()
        assertTrue(repository.subscriptions.first().isEmpty())

        val restoredPayload = VaultCryptoEngine.decrypt(vaultJson, "vault-secret-123")
        householdAndRatesRepository.restoreBackupPayload(restoredPayload)
        assertEquals(seeded.size, repository.subscriptions.first().size)
    }

    @Test
    fun householdAndRatesRepository_sanitizesInvalidFxRatesEpochDaysAndOrphanFkEntries() = runBlocking {
        val validSub =
            SubscriptionRecord(
                id = "sub-valid",
                name = "Valid Sub",
                category = SubscriptionCategory.PRODUCTIVITY,
                amount = 10.0,
                currencyCode = "USD",
                billingCycle = BillingCycle.MONTHLY,
                anchorEpochDay = -999_999_999L,
                nextRenewalEpochDay = 999_999_999L,
                sharedSeats = 2,
            )
        val payload =
            SubRadarBackupPayload(
                exportedAtEpochMillis = 1_750_000_000_000L,
                preferences = UserPreferences(),
                subscriptions = listOf(validSub),
                priceHistory =
                listOf(
                    PriceHistoryEntry("h-ok", "sub-valid", 8.0, 10.0, "USD", fixedToday.toEpochDay()),
                    PriceHistoryEntry("h-orphan", "sub-missing", 8.0, 10.0, "USD", fixedToday.toEpochDay()),
                ),
                paymentLogs = emptyList(),
                seatAllocations =
                listOf(
                    SeatAllocation("s-ok", "sub-valid", "Alex", seatCount = 1),
                    SeatAllocation("s-orphan", "sub-missing", "Ghost", seatCount = 1),
                ),
                fxRates =
                listOf(
                    FxRateEntry("USD", "US Dollar", "$", 1.0),
                    FxRateEntry("BAD", "Invalid Zero", "?", 0.0, isCustomOverride = true),
                    FxRateEntry("NAN", "Invalid NaN", "?", Double.NaN, isCustomOverride = true),
                ),
            )

        householdAndRatesRepository.restoreBackupPayload(payload)

        val subs = repository.subscriptions.first()
        assertEquals(1, subs.size)
        val restoredSub = subs.single()
        assertTrue(restoredSub.anchorEpochDay >= 0L)
        assertTrue(restoredSub.nextRenewalEpochDay <= LocalDate.of(2200, 12, 31).toEpochDay())
        assertEquals(listOf("h-ok"), repository.priceHistory.first().map { it.id })
        assertEquals(listOf("s-ok"), householdAndRatesRepository.seatAllocations.first().map { it.id })
        val rates = householdAndRatesRepository.fxRates.first()
        assertTrue("BAD" !in rates)
        assertTrue("NAN" !in rates)
    }
}
