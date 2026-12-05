package io.appfactory.subradar.platform

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.subradar.data.local.SubRadarDatabase
import io.appfactory.subradar.data.preferences.UserPreferencesRepository
import io.appfactory.subradar.data.repository.HouseholdAndRatesRepository
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.model.BillingCycle
import io.appfactory.subradar.domain.model.PriceHistoryEntry
import io.appfactory.subradar.domain.model.SeatAllocation
import io.appfactory.subradar.domain.model.SubRadarBackupPayload
import io.appfactory.subradar.domain.model.SubscriptionCategory
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class PlatformCloudSyncRepositoryTest {
    private lateinit var database: SubRadarDatabase
    private lateinit var testScope: CoroutineScope
    private lateinit var tempDir: File
    private lateinit var householdAndRatesRepository: HouseholdAndRatesRepository
    private lateinit var syncRepository: PlatformCloudSyncRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database =
            Room
                .inMemoryDatabaseBuilder(context, SubRadarDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        tempDir = Files.createTempDirectory("subradar-play-sync-test").toFile()
        val prefsDataStore =
            PreferenceDataStoreFactory.create(scope = testScope) {
                File(tempDir, "prefs.preferences_pb")
            }
        val prefsRepository = UserPreferencesRepository(prefsDataStore)
        householdAndRatesRepository = HouseholdAndRatesRepository(database, prefsRepository)
        syncRepository =
            PlatformCloudSyncRepository(
                context = context,
                householdAndRatesRepository = householdAndRatesRepository,
                preferencesRepository = prefsRepository,
                scope = testScope,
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
    fun encodeBoundedBackupJson_filtersSeatAllocationsAndPriceHistoryToKeptSubscriptions() = runBlocking {
        val today = LocalDate.of(2026, 6, 1).toEpochDay()
        val largeNote = "x".repeat(1_300)
        val subs =
            (0 until 450).map { idx ->
                SubscriptionRecord(
                    id = "sub-$idx",
                    name = "Service $idx",
                    category = SubscriptionCategory.PRODUCTIVITY,
                    amount = 9.99,
                    currencyCode = "USD",
                    billingCycle = BillingCycle.MONTHLY,
                    anchorEpochDay = today,
                    nextRenewalEpochDay = today + 10L,
                    notes = largeNote,
                    sharedSeats = 2,
                )
            }
        val seats =
            listOf(
                SeatAllocation("seat-kept", "sub-0", "Alex", seatCount = 1),
                SeatAllocation("seat-dropped", "sub-449", "Jordan", seatCount = 1),
            )
        val history =
            listOf(
                PriceHistoryEntry("hist-kept", "sub-0", 7.99, 9.99, "USD", today),
                PriceHistoryEntry("hist-dropped", "sub-449", 7.99, 9.99, "USD", today),
            )
        val payload =
            SubRadarBackupPayload(
                exportedAtEpochMillis = 1_750_000_000_000L,
                preferences = UserPreferences(),
                subscriptions = subs,
                priceHistory = history,
                paymentLogs = emptyList(),
                seatAllocations = seats,
                fxRates = CurrencyNormalizer.defaultRates,
            )

        val encoded = syncRepository.encodeBoundedBackupJson(payload)
        val decoded = Json { ignoreUnknownKeys = true }.decodeFromString<SubRadarBackupPayload>(encoded)

        assertEquals(400, decoded.subscriptions.size)
        val keptIds = decoded.subscriptions.mapTo(HashSet()) { it.id }
        assertTrue(decoded.seatAllocations.all { it.subscriptionId in keptIds })
        assertTrue(decoded.priceHistory.all { it.subscriptionId in keptIds })
        assertEquals(listOf("seat-kept"), decoded.seatAllocations.map { it.id })

        // Restoring the truncated payload into Room must succeed with zero FK constraint errors
        householdAndRatesRepository.restoreBackupPayload(decoded)
        assertEquals(listOf("seat-kept"), householdAndRatesRepository.seatAllocations.first().map { it.id })
    }
}
