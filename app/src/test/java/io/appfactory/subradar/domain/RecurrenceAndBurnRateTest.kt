package io.appfactory.subradar.domain

import io.appfactory.subradar.domain.engine.BurnRateAnalyzer
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.engine.RecurrenceEngine
import io.appfactory.subradar.domain.model.BillingCycle
import io.appfactory.subradar.domain.model.SubscriptionCategory
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecurrenceAndBurnRateTest {
    @Test
    fun monthlyAnchor_preservesEndOfMonthWithoutDrift() {
        val anchor = LocalDate.of(2025, 1, 31)
        val feb = RecurrenceEngine.nextOccurrence(anchor, BillingCycle.MONTHLY, null, LocalDate.of(2025, 2, 1))
        val mar = RecurrenceEngine.nextOccurrence(anchor, BillingCycle.MONTHLY, null, LocalDate.of(2025, 3, 1))
        val apr = RecurrenceEngine.nextOccurrence(anchor, BillingCycle.MONTHLY, null, LocalDate.of(2025, 4, 1))

        assertEquals(LocalDate.of(2025, 2, 28), feb)
        assertEquals(LocalDate.of(2025, 3, 31), mar)
        assertEquals(LocalDate.of(2025, 4, 30), apr)
    }

    @Test
    fun customDaysAndBiweekly_computeExactOccurrencesAndAnnualization() {
        val today = LocalDate.of(2026, 3, 1)
        val sub =
            SubscriptionRecord(
                id = "sub-custom",
                name = "Water Filter",
                category = SubscriptionCategory.UTILITIES_BILLS,
                amount = 10.0,
                currencyCode = "USD",
                billingCycle = BillingCycle.CUSTOM_DAYS,
                customIntervalDays = 10,
                anchorEpochDay = today.toEpochDay(),
                nextRenewalEpochDay = today.toEpochDay(),
            )
        val occurrences = RecurrenceEngine.occurrencesBetween(sub, today, today.plusDays(29))
        assertEquals(listOf(today, today.plusDays(10), today.plusDays(20)), occurrences)

        val biweeklyMonthly = RecurrenceEngine.monthlyEquivalent(14.0, BillingCycle.BIWEEKLY)
        assertEquals(30.33, biweeklyMonthly, 0.01)
    }

    @Test
    fun currencyNormalizer_convertsAndFormatsZeroDecimalCurrencies() {
        val rates = CurrencyNormalizer.defaultRateMap()
        val eurToUsd = CurrencyNormalizer.convert(9.20, "EUR", "USD", rates)
        assertEquals(10.00, eurToUsd, 0.01)

        assertEquals("¥1,520", CurrencyNormalizer.formatMoney(1520.0, "JPY", rates))
        assertEquals("$15.49", CurrencyNormalizer.formatMoney(15.49, "USD", rates))
    }

    @Test
    fun burnRateAnalyzer_separatesPaidFromPendingTrialsAndTracksUrgentTrials() {
        val today = LocalDate.of(2026, 4, 1)
        val rates = CurrencyNormalizer.defaultRateMap()
        val subs =
            listOf(
                SubscriptionRecord(
                    id = "s1",
                    name = "Streaming",
                    category = SubscriptionCategory.STREAMING,
                    amount = 20.0,
                    currencyCode = "USD",
                    billingCycle = BillingCycle.MONTHLY,
                    anchorEpochDay = today.plusDays(3).toEpochDay(),
                    nextRenewalEpochDay = today.plusDays(3).toEpochDay(),
                    status = SubscriptionStatus.ACTIVE,
                ),
                SubscriptionRecord(
                    id = "s2",
                    name = "AI Trial",
                    category = SubscriptionCategory.CLOUD_AI,
                    amount = 30.0,
                    currencyCode = "USD",
                    billingCycle = BillingCycle.MONTHLY,
                    anchorEpochDay = today.plusDays(2).toEpochDay(),
                    nextRenewalEpochDay = today.plusDays(2).toEpochDay(),
                    status = SubscriptionStatus.FREE_TRIAL,
                    trialEndEpochDay = today.plusDays(2).toEpochDay(),
                ),
                SubscriptionRecord(
                    id = "s3",
                    name = "Paused Gym",
                    category = SubscriptionCategory.FITNESS_HEALTH,
                    amount = 50.0,
                    currencyCode = "USD",
                    billingCycle = BillingCycle.MONTHLY,
                    anchorEpochDay = today.plusDays(5).toEpochDay(),
                    nextRenewalEpochDay = today.plusDays(5).toEpochDay(),
                    status = SubscriptionStatus.PAUSED,
                ),
            )

        val summary = BurnRateAnalyzer.analyze(subs, "USD", rates, today)
        assertEquals(20.0, summary.currentMonthlyBurn, 0.01)
        assertEquals(240.0, summary.currentAnnualBurn, 0.01)
        assertEquals(30.0, summary.trialPendingMonthlyIncrease, 0.01)
        assertEquals(50.0, summary.projectedMonthlyWithTrials, 0.01)
        assertEquals(1, summary.activePaidCount)
        assertEquals(1, summary.activeTrialCount)
        assertEquals(1, summary.pausedCount)
        assertEquals(1, summary.urgentTrials.size)
        assertTrue(summary.thirtyDayCalendar.size == 30)
        assertEquals(100.0, summary.categoryBreakdown.single().sharePercent, 0.01)
    }
}
