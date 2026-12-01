package io.appfactory.subradar.domain.engine

import io.appfactory.subradar.domain.model.BurnRateSummary
import io.appfactory.subradar.domain.model.CategorySpend
import io.appfactory.subradar.domain.model.DailyRenewalBucket
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.SubscriptionCategory
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import io.appfactory.subradar.domain.model.UpcomingRenewalItem
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Computes normalized monthly/annual burn-rate, category shares,
 * urgent trial countdowns, and a 30-day renewal calendar strip.
 */
object BurnRateAnalyzer {
    private const val CALENDAR_WINDOW_DAYS = 30
    private const val URGENT_TRIAL_DAYS = 7L

    fun analyze(
        subscriptions: List<SubscriptionRecord>,
        baseCurrencyCode: String,
        rates: Map<String, FxRateEntry>,
        today: LocalDate,
    ): BurnRateSummary {
        val activePaid = subscriptions.filter { it.status == SubscriptionStatus.ACTIVE }
        val activeTrials = subscriptions.filter { it.status == SubscriptionStatus.FREE_TRIAL }

        val paidMonthlyTotal =
            RecurrenceEngine.roundCurrency(
                activePaid.sumOf { sub -> monthlyBaseAmount(sub, baseCurrencyCode, rates) },
            )
        val paidAnnualTotal =
            RecurrenceEngine.roundCurrency(
                activePaid.sumOf { sub -> annualBaseAmount(sub, baseCurrencyCode, rates) },
            )
        val trialPendingMonthly =
            RecurrenceEngine.roundCurrency(
                activeTrials.sumOf { sub -> monthlyBaseAmount(sub, baseCurrencyCode, rates) },
            )

        val categoryBreakdown = buildCategoryBreakdown(activePaid, baseCurrencyCode, rates, paidMonthlyTotal)
        val windowEnd = today.plusDays(CALENDAR_WINDOW_DAYS.toLong() - 1L)
        val upcoming30 = buildUpcomingItems(subscriptions, baseCurrencyCode, rates, today, windowEnd)
        val upcoming7 = upcoming30.filter { it.daysRemaining in 0L..7L }
        val urgentTrials =
            upcoming30.filter { it.isFreeTrialExpiry && it.daysRemaining <= URGENT_TRIAL_DAYS }
        val calendar = buildCalendarBuckets(today, upcoming30)

        return BurnRateSummary(
            baseCurrencyCode = baseCurrencyCode,
            currentMonthlyBurn = paidMonthlyTotal,
            currentAnnualBurn = paidAnnualTotal,
            trialPendingMonthlyIncrease = trialPendingMonthly,
            projectedMonthlyWithTrials = RecurrenceEngine.roundCurrency(paidMonthlyTotal + trialPendingMonthly),
            activePaidCount = activePaid.size,
            activeTrialCount = activeTrials.size,
            pausedCount = subscriptions.count { it.status == SubscriptionStatus.PAUSED },
            cancelledCount = subscriptions.count { it.status == SubscriptionStatus.CANCELLED },
            categoryBreakdown = categoryBreakdown,
            upcoming30Days = upcoming30,
            upcoming7Days = upcoming7,
            urgentTrials = urgentTrials,
            thirtyDayCalendar = calendar,
        )
    }

    fun monthlyBaseAmount(
        subscription: SubscriptionRecord,
        baseCurrencyCode: String,
        rates: Map<String, FxRateEntry>,
    ): Double {
        val nativeMonthly =
            RecurrenceEngine.monthlyEquivalent(
                amount = subscription.amount,
                cycle = subscription.billingCycle,
                customIntervalDays = subscription.customIntervalDays,
            )
        return CurrencyNormalizer.convert(nativeMonthly, subscription.currencyCode, baseCurrencyCode, rates)
    }

    fun annualBaseAmount(
        subscription: SubscriptionRecord,
        baseCurrencyCode: String,
        rates: Map<String, FxRateEntry>,
    ): Double {
        val nativeAnnual =
            RecurrenceEngine.annualEquivalent(
                amount = subscription.amount,
                cycle = subscription.billingCycle,
                customIntervalDays = subscription.customIntervalDays,
            )
        return CurrencyNormalizer.convert(nativeAnnual, subscription.currencyCode, baseCurrencyCode, rates)
    }

    private fun buildCategoryBreakdown(
        activePaid: List<SubscriptionRecord>,
        baseCurrencyCode: String,
        rates: Map<String, FxRateEntry>,
        totalMonthly: Double,
    ): List<CategorySpend> {
        val grouped = activePaid.groupBy { it.category }
        return SubscriptionCategory.entries
            .mapNotNull { category ->
                val items = grouped[category].orEmpty()
                if (items.isEmpty()) return@mapNotNull null
                val monthly =
                    RecurrenceEngine.roundCurrency(
                        items.sumOf { monthlyBaseAmount(it, baseCurrencyCode, rates) },
                    )
                val annual =
                    RecurrenceEngine.roundCurrency(
                        items.sumOf { annualBaseAmount(it, baseCurrencyCode, rates) },
                    )
                val share =
                    if (totalMonthly > 0.0) {
                        RecurrenceEngine.roundCurrency((monthly / totalMonthly) * 100.0)
                    } else {
                        0.0
                    }
                CategorySpend(
                    category = category,
                    monthlyNormalized = monthly,
                    annualNormalized = annual,
                    sharePercent = share,
                    activeCount = items.size,
                )
            }
            .sortedByDescending { it.monthlyNormalized }
    }

    private fun buildUpcomingItems(
        subscriptions: List<SubscriptionRecord>,
        baseCurrencyCode: String,
        rates: Map<String, FxRateEntry>,
        today: LocalDate,
        windowEnd: LocalDate,
    ): List<UpcomingRenewalItem> {
        val items = mutableListOf<UpcomingRenewalItem>()
        subscriptions.forEach { sub ->
            val dates = RecurrenceEngine.occurrencesBetween(sub, today, windowEnd)
            val monthlyBase = monthlyBaseAmount(sub, baseCurrencyCode, rates)
            val dueBase = CurrencyNormalizer.convert(sub.amount, sub.currencyCode, baseCurrencyCode, rates)
            val isTrial = sub.status == SubscriptionStatus.FREE_TRIAL
            dates.forEach { dueDate ->
                val daysLeft = ChronoUnit.DAYS.between(today, dueDate)
                items.add(
                    UpcomingRenewalItem(
                        subscription = sub,
                        dueEpochDay = dueDate.toEpochDay(),
                        daysRemaining = daysLeft,
                        normalizedMonthlyBaseAmount = monthlyBase,
                        normalizedDueBaseAmount = dueBase,
                        isFreeTrialExpiry = isTrial,
                        isUrgentTrial = isTrial && daysLeft <= URGENT_TRIAL_DAYS,
                    ),
                )
            }
        }
        return items.sortedWith(compareBy<UpcomingRenewalItem> { it.dueEpochDay }.thenByDescending { it.isUrgentTrial })
    }

    private fun buildCalendarBuckets(
        today: LocalDate,
        upcoming30: List<UpcomingRenewalItem>,
    ): List<DailyRenewalBucket> {
        val grouped = upcoming30.groupBy { it.dueEpochDay }
        return (0 until CALENDAR_WINDOW_DAYS).map { offset ->
            val dayEpoch = today.plusDays(offset.toLong()).toEpochDay()
            val dayItems = grouped[dayEpoch].orEmpty()
            DailyRenewalBucket(
                epochDay = dayEpoch,
                items = dayItems,
                totalDueBaseAmount = RecurrenceEngine.roundCurrency(dayItems.sumOf { it.normalizedDueBaseAmount }),
                hasTrialExpiry = dayItems.any { it.isFreeTrialExpiry },
            )
        }
    }
}
