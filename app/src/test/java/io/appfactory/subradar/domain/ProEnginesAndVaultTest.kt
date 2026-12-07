package io.appfactory.subradar.domain

import io.appfactory.subradar.domain.engine.AnnualReportInput
import io.appfactory.subradar.domain.engine.BackupReportFormatter
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.engine.PriceHikeAnalyzer
import io.appfactory.subradar.domain.engine.RenewalAlertPlanner
import io.appfactory.subradar.domain.engine.SavingsSimulatorEngine
import io.appfactory.subradar.domain.engine.SeatSplitterEngine
import io.appfactory.subradar.domain.engine.SimulationScenario
import io.appfactory.subradar.domain.engine.VaultCryptoEngine
import io.appfactory.subradar.domain.engine.VaultDecryptionException
import io.appfactory.subradar.domain.engine.VaultErrorReason
import io.appfactory.subradar.domain.model.BillingCycle
import io.appfactory.subradar.domain.model.PaymentLogEntry
import io.appfactory.subradar.domain.model.PriceHistoryEntry
import io.appfactory.subradar.domain.model.SeatAllocation
import io.appfactory.subradar.domain.model.SubRadarBackupPayload
import io.appfactory.subradar.domain.model.SubRadarEncryptedVault
import io.appfactory.subradar.domain.model.SubscriptionCategory
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import io.appfactory.subradar.domain.model.UserPreferences
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Base64

class ProEnginesAndVaultTest {
    private val today = LocalDate.of(2026, 5, 10)
    private val rates = CurrencyNormalizer.defaultRateMap()

    @Test
    fun savingsSimulator_calculatesCancelAndAnnualSwitchSavings() {
        val subs =
            listOf(
                SubscriptionRecord(
                    id = "sub-1",
                    name = "Design Suite",
                    category = SubscriptionCategory.PRODUCTIVITY,
                    amount = 15.0,
                    currencyCode = "USD",
                    billingCycle = BillingCycle.MONTHLY,
                    anchorEpochDay = today.toEpochDay(),
                    nextRenewalEpochDay = today.toEpochDay(),
                    annualDiscountAmount = 144.0,
                ),
                SubscriptionRecord(
                    id = "sub-2",
                    name = "Streaming Plus",
                    category = SubscriptionCategory.STREAMING,
                    amount = 10.0,
                    currencyCode = "USD",
                    billingCycle = BillingCycle.MONTHLY,
                    anchorEpochDay = today.toEpochDay(),
                    nextRenewalEpochDay = today.toEpochDay(),
                ),
            )

        val result =
            SavingsSimulatorEngine.simulate(
                subscriptions = subs,
                scenario =
                SimulationScenario(
                    cancelledIds = setOf("sub-2"),
                    switchedToAnnualIds = setOf("sub-1"),
                ),
                baseCurrencyCode = "USD",
                rates = rates,
            )

        assertEquals(300.0, result.baselineAnnualBurn, 0.01)
        assertEquals(144.0, result.simulatedAnnualBurn, 0.01)
        assertEquals(156.0, result.annualSavings, 0.01)
        assertEquals(52.0, result.savingsPercent, 0.01)
    }

    @Test
    fun priceHikeAnalyzer_computesCumulativeInflationAndHikeCount() {
        val sub =
            SubscriptionRecord(
                id = "sub-nfx",
                name = "Netflix",
                category = SubscriptionCategory.STREAMING,
                amount = 15.0,
                currencyCode = "USD",
                billingCycle = BillingCycle.MONTHLY,
                anchorEpochDay = today.toEpochDay(),
                nextRenewalEpochDay = today.toEpochDay(),
            )
        val history =
            listOf(
                PriceHistoryEntry("h1", "sub-nfx", 10.0, 12.0, "USD", today.minusDays(300).toEpochDay()),
                PriceHistoryEntry("h2", "sub-nfx", 12.0, 15.0, "USD", today.minusDays(60).toEpochDay()),
            )
        val summary = PriceHikeAnalyzer.summarize(sub, history)
        assertEquals(10.0, summary.baselineAmount, 0.01)
        assertEquals(50.0, summary.cumulativeInflationPercent, 0.01)
        assertEquals(25.0, summary.lastChangePercent, 0.01)
        assertEquals(2, summary.hikeCount)
    }

    @Test
    fun seatSplitter_calculatesMemberSharesAndUnsettledTotal() {
        val sub =
            SubscriptionRecord(
                id = "sub-fam",
                name = "Spotify Family",
                category = SubscriptionCategory.STREAMING,
                amount = 20.0,
                currencyCode = "USD",
                billingCycle = BillingCycle.MONTHLY,
                anchorEpochDay = today.toEpochDay(),
                nextRenewalEpochDay = today.toEpochDay(),
                sharedSeats = 4,
            )
        val seats =
            listOf(
                SeatAllocation("m1", "sub-fam", "Alex", seatCount = 1, isSettledForCurrentCycle = true),
                SeatAllocation("m2", "sub-fam", "Maya", seatCount = 2, isSettledForCurrentCycle = false),
            )
        val split = SeatSplitterEngine.calculate(sub, seats, "USD", rates)
        assertEquals(3, split.totalAllocatedSeats)
        assertEquals(1, split.ownerSeatsRemaining)
        assertEquals(5.0, split.ownerMonthlyShareBase, 0.01)
        assertEquals(10.0, split.unsettledCycleBaseTotal, 0.01)
    }

    @Test
    fun renewalAlertPlanner_filtersByLeadWindowAndSortsTrialsFirst() {
        val subs =
            listOf(
                SubscriptionRecord(
                    id = "a1",
                    name = "Paid Due Soon",
                    category = SubscriptionCategory.UTILITIES_BILLS,
                    amount = 40.0,
                    currencyCode = "USD",
                    billingCycle = BillingCycle.MONTHLY,
                    anchorEpochDay = today.plusDays(2).toEpochDay(),
                    nextRenewalEpochDay = today.plusDays(2).toEpochDay(),
                    reminderDaysBefore = 3,
                ),
                SubscriptionRecord(
                    id = "a2",
                    name = "Trial Ending Soon",
                    category = SubscriptionCategory.PRODUCTIVITY,
                    amount = 20.0,
                    currencyCode = "USD",
                    billingCycle = BillingCycle.MONTHLY,
                    anchorEpochDay = today.plusDays(2).toEpochDay(),
                    nextRenewalEpochDay = today.plusDays(2).toEpochDay(),
                    status = SubscriptionStatus.FREE_TRIAL,
                    trialEndEpochDay = today.plusDays(2).toEpochDay(),
                    reminderDaysBefore = 3,
                ),
                SubscriptionRecord(
                    id = "a3",
                    name = "Far Out",
                    category = SubscriptionCategory.GAMING,
                    amount = 10.0,
                    currencyCode = "USD",
                    billingCycle = BillingCycle.MONTHLY,
                    anchorEpochDay = today.plusDays(15).toEpochDay(),
                    nextRenewalEpochDay = today.plusDays(15).toEpochDay(),
                    reminderDaysBefore = 3,
                ),
            )
        val alerts = RenewalAlertPlanner.dueAlerts(subs, today, notificationsEnabled = true)
        assertEquals(listOf("a2", "a1"), alerts.map { it.subscriptionId })
        assertTrue(RenewalAlertPlanner.dueAlerts(subs, today, notificationsEnabled = false).isEmpty())
    }

    @Test
    fun vaultCryptoAndCsvExport_roundTripAndRejectWrongPassword() {
        val sub =
            SubscriptionRecord(
                id = "v1",
                name = "Proton, Unlimited",
                category = SubscriptionCategory.PRODUCTIVITY,
                amount = 12.99,
                currencyCode = "USD",
                billingCycle = BillingCycle.MONTHLY,
                anchorEpochDay = today.toEpochDay(),
                nextRenewalEpochDay = today.toEpochDay(),
            )
        val log =
            PaymentLogEntry(
                id = "p1",
                subscriptionId = "v1",
                subscriptionName = "Proton, Unlimited",
                category = SubscriptionCategory.PRODUCTIVITY,
                amountPaid = 12.99,
                currencyCode = "USD",
                normalizedBaseAmount = 12.99,
                baseCurrencyCode = "USD",
                paidEpochDay = today.toEpochDay(),
            )
        val payload =
            SubRadarBackupPayload(
                exportedAtEpochMillis = 123456789L,
                preferences = UserPreferences(baseCurrencyCode = "EUR"),
                subscriptions = listOf(sub),
                priceHistory = emptyList(),
                paymentLogs = listOf(log),
                seatAllocations = emptyList(),
                fxRates = CurrencyNormalizer.defaultRates,
            )

        val encrypted = VaultCryptoEngine.encrypt(payload, "correct-horse-99", iterations = 10_000)
        val decrypted = VaultCryptoEngine.decrypt(encrypted, "correct-horse-99")
        assertEquals("EUR", decrypted.preferences.baseCurrencyCode)
        assertEquals(1, decrypted.subscriptions.size)
        assertEquals("Proton, Unlimited", decrypted.subscriptions.single().name)

        val wrongErr =
            assertThrows(VaultDecryptionException::class.java) {
                VaultCryptoEngine.decrypt(encrypted, "wrong-password")
            }
        assertEquals(VaultErrorReason.WRONG_PASSWORD_OR_TAMPERED, wrongErr.reason)

        val emptyErr =
            assertThrows(VaultDecryptionException::class.java) {
                VaultCryptoEngine.decrypt(encrypted, "   ")
            }
        assertEquals(VaultErrorReason.EMPTY_PASSWORD, emptyErr.reason)

        val csv = BackupReportFormatter.subscriptionsToCsv(listOf(sub), "USD", rates)
        assertTrue(csv.contains("\"Proton, Unlimited\""))
        val annual =
            BackupReportFormatter.buildAnnualExpenseReport(
                AnnualReportInput(2026, listOf(sub), listOf(log), "USD", rates, today),
            )
        assertEquals(12.99, annual.loggedAnnualTotal, 0.01)
    }

    @Test
    fun vaultCrypto_rejectsInvalidVersionKdfIterationsSaltAndIv() {
        val payload =
            SubRadarBackupPayload(
                exportedAtEpochMillis = 123456789L,
                preferences = UserPreferences(),
                subscriptions = emptyList(),
                priceHistory = emptyList(),
                paymentLogs = emptyList(),
                seatAllocations = emptyList(),
                fxRates = CurrencyNormalizer.defaultRates,
            )
        val validJson = VaultCryptoEngine.encrypt(payload, "correct-horse-99", iterations = 10_000)
        val validEnvelope = Json.decodeFromString<SubRadarEncryptedVault>(validJson)
        val b64 = Base64.getEncoder()

        val tamperedEnvelopes =
            listOf(
                validEnvelope.copy(version = 2),
                validEnvelope.copy(kdf = "PBKDF2WithHmacSHA1"),
                validEnvelope.copy(iterations = 500),
                validEnvelope.copy(iterations = 2_000_000),
                validEnvelope.copy(saltBase64 = b64.encodeToString(ByteArray(4))),
                validEnvelope.copy(saltBase64 = b64.encodeToString(ByteArray(65))),
                validEnvelope.copy(ivBase64 = b64.encodeToString(ByteArray(8))),
                validEnvelope.copy(ivBase64 = b64.encodeToString(ByteArray(16))),
            )

        tamperedEnvelopes.forEach { tampered ->
            assertThrows(VaultDecryptionException::class.java) {
                VaultCryptoEngine.decrypt(Json.encodeToString(tampered), "correct-horse-99")
            }
        }
    }
}
