package io.appfactory.subradar.domain.engine

import io.appfactory.subradar.domain.model.BillingCycle
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max

/**
 * Pure-Kotlin recurrence, date projection, and trial countdown engine.
 * Preserves calendar anchor day-of-month (e.g., Jan 31 -> Feb 28 -> Mar 31) without drift.
 */
object RecurrenceEngine {
    private const val DAYS_PER_YEAR = 365.0
    private const val MONTHS_PER_YEAR = 12.0
    private const val WEEKS_PER_YEAR = 52.0
    private const val BIWEEKS_PER_YEAR = 26.0
    private const val QUARTERS_PER_YEAR = 4.0

    fun monthlyEquivalent(amount: Double, cycle: BillingCycle, customIntervalDays: Int? = null): Double =
        roundCurrency(annualEquivalent(amount, cycle, customIntervalDays) / MONTHS_PER_YEAR)

    fun annualEquivalent(amount: Double, cycle: BillingCycle, customIntervalDays: Int? = null): Double {
        val safeAmount = max(0.0, amount)
        val cyclesPerYear =
            when (cycle) {
                BillingCycle.WEEKLY -> WEEKS_PER_YEAR
                BillingCycle.BIWEEKLY -> BIWEEKS_PER_YEAR
                BillingCycle.MONTHLY -> MONTHS_PER_YEAR
                BillingCycle.QUARTERLY -> QUARTERS_PER_YEAR
                BillingCycle.YEARLY -> 1.0
                BillingCycle.CUSTOM_DAYS -> DAYS_PER_YEAR / max(1, customIntervalDays ?: 30).toDouble()
            }
        return roundCurrency(safeAmount * cyclesPerYear)
    }

    /**
     * Returns occurrence date at [stepIndex] >= 0 starting from [anchor].
     */
    fun occurrenceAtStep(
        anchor: LocalDate,
        cycle: BillingCycle,
        customIntervalDays: Int?,
        stepIndex: Long,
    ): LocalDate {
        val safeStep = max(0L, stepIndex)
        return when (cycle) {
            BillingCycle.WEEKLY -> anchor.plusWeeks(safeStep)
            BillingCycle.BIWEEKLY -> anchor.plusWeeks(safeStep * 2L)
            BillingCycle.MONTHLY -> anchor.plusMonths(safeStep)
            BillingCycle.QUARTERLY -> anchor.plusMonths(safeStep * 3L)
            BillingCycle.YEARLY -> anchor.plusYears(safeStep)
            BillingCycle.CUSTOM_DAYS -> anchor.plusDays(safeStep * max(1, customIntervalDays ?: 30).toLong())
        }
    }

    /**
     * Computes the earliest recurrence occurrence on or after [referenceDate]
     * (or strictly after when [inclusive] is false).
     */
    fun nextOccurrence(
        anchor: LocalDate,
        cycle: BillingCycle,
        customIntervalDays: Int? = null,
        referenceDate: LocalDate,
        inclusive: Boolean = true,
    ): LocalDate {
        val threshold = if (inclusive) referenceDate else referenceDate.plusDays(1)
        if (!anchor.isBefore(threshold)) return anchor

        var step = estimateStartingStep(anchor, cycle, customIntervalDays, threshold)
        var candidate = occurrenceAtStep(anchor, cycle, customIntervalDays, step)
        while (!candidate.isBefore(threshold) && step > 0L) {
            val prev = occurrenceAtStep(anchor, cycle, customIntervalDays, step - 1L)
            if (prev.isBefore(threshold)) break
            step -= 1L
            candidate = prev
        }
        while (candidate.isBefore(threshold)) {
            step += 1L
            candidate = occurrenceAtStep(anchor, cycle, customIntervalDays, step)
        }
        return candidate
    }

    private fun estimateStartingStep(
        anchor: LocalDate,
        cycle: BillingCycle,
        customIntervalDays: Int?,
        threshold: LocalDate,
    ): Long = when (cycle) {
        BillingCycle.WEEKLY -> max(0L, ChronoUnit.DAYS.between(anchor, threshold) / 7L)
        BillingCycle.BIWEEKLY -> max(0L, ChronoUnit.DAYS.between(anchor, threshold) / 14L)
        BillingCycle.MONTHLY -> max(0L, ChronoUnit.MONTHS.between(anchor, threshold))
        BillingCycle.QUARTERLY -> max(0L, ChronoUnit.MONTHS.between(anchor, threshold) / 3L)
        BillingCycle.YEARLY -> max(0L, ChronoUnit.YEARS.between(anchor, threshold))
        BillingCycle.CUSTOM_DAYS -> {
            val interval = max(1, customIntervalDays ?: 30).toLong()
            max(0L, ChronoUnit.DAYS.between(anchor, threshold) / interval)
        }
    }

    /**
     * Returns all due dates for [subscription] within [[startDate], [endDate]] inclusive.
     */
    fun occurrencesBetween(
        subscription: SubscriptionRecord,
        startDate: LocalDate,
        endDate: LocalDate,
    ): List<LocalDate> {
        val inactive =
            subscription.status == SubscriptionStatus.PAUSED ||
                subscription.status == SubscriptionStatus.CANCELLED
        val results =
            when {
                endDate.isBefore(startDate) || inactive -> emptyList()
                subscription.status == SubscriptionStatus.FREE_TRIAL -> {
                    val trialEnd = effectiveDueDate(subscription)
                    if (!trialEnd.isBefore(startDate) && !trialEnd.isAfter(endDate)) {
                        listOf(trialEnd)
                    } else {
                        emptyList()
                    }
                }
                else -> collectRecurringDates(subscription, startDate, endDate)
            }
        return results
    }

    private fun collectRecurringDates(
        subscription: SubscriptionRecord,
        startDate: LocalDate,
        endDate: LocalDate,
    ): List<LocalDate> {
        val anchor = LocalDate.ofEpochDay(subscription.anchorEpochDay)
        val firstDue = LocalDate.ofEpochDay(subscription.nextRenewalEpochDay)
        var current =
            if (!firstDue.isBefore(startDate)) {
                firstDue
            } else {
                nextOccurrence(
                    anchor = anchor,
                    cycle = subscription.billingCycle,
                    customIntervalDays = subscription.customIntervalDays,
                    referenceDate = startDate,
                    inclusive = true,
                )
            }
        val dates = mutableListOf<LocalDate>()
        var guard = 0
        while (!current.isAfter(endDate) && guard < 400) {
            dates.add(current)
            current =
                nextOccurrence(
                    anchor = anchor,
                    cycle = subscription.billingCycle,
                    customIntervalDays = subscription.customIntervalDays,
                    referenceDate = current,
                    inclusive = false,
                )
            guard++
        }
        return dates
    }

    fun effectiveDueDate(subscription: SubscriptionRecord): LocalDate =
        if (subscription.status == SubscriptionStatus.FREE_TRIAL && subscription.trialEndEpochDay != null) {
            LocalDate.ofEpochDay(subscription.trialEndEpochDay)
        } else {
            LocalDate.ofEpochDay(subscription.nextRenewalEpochDay)
        }

    fun daysUntilDue(subscription: SubscriptionRecord, today: LocalDate): Long =
        ChronoUnit.DAYS.between(today, effectiveDueDate(subscription))

    fun roundCurrency(value: Double): Double = CurrencyNormalizer.roundCurrency(value)
}

/**
 * Pure-Kotlin subscription cycle advancement, snooze, and trial countdown operations.
 */
object SubscriptionLifecycleOps {
    fun trialDaysRemaining(subscription: SubscriptionRecord, today: LocalDate): Int? {
        if (subscription.status != SubscriptionStatus.FREE_TRIAL) return null
        val endEpoch = subscription.trialEndEpochDay ?: subscription.nextRenewalEpochDay
        return ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(endEpoch)).toInt()
    }

    fun advanceAfterPayment(
        subscription: SubscriptionRecord,
        paymentDate: LocalDate,
        nowMillis: Long,
    ): SubscriptionRecord {
        val anchor = LocalDate.ofEpochDay(subscription.anchorEpochDay)
        val baseReference = maxOf(RecurrenceEngine.effectiveDueDate(subscription), paymentDate)
        val nextDue =
            RecurrenceEngine.nextOccurrence(
                anchor = anchor,
                cycle = subscription.billingCycle,
                customIntervalDays = subscription.customIntervalDays,
                referenceDate = baseReference,
                inclusive = false,
            )
        return subscription.copy(
            status =
            if (subscription.status == SubscriptionStatus.FREE_TRIAL) {
                SubscriptionStatus.ACTIVE
            } else {
                subscription.status
            },
            trialEndEpochDay =
            if (subscription.status == SubscriptionStatus.FREE_TRIAL) {
                null
            } else {
                subscription.trialEndEpochDay
            },
            nextRenewalEpochDay = nextDue.toEpochDay(),
            updatedAtEpochMillis = nowMillis,
        )
    }

    fun snoozeDueDate(subscription: SubscriptionRecord, days: Long = 1L, nowMillis: Long): SubscriptionRecord {
        val safeDays = max(1L, days)
        return if (subscription.status == SubscriptionStatus.FREE_TRIAL) {
            val baseEpoch = subscription.trialEndEpochDay ?: subscription.nextRenewalEpochDay
            val snoozed = LocalDate.ofEpochDay(baseEpoch).plusDays(safeDays).toEpochDay()
            subscription.copy(
                trialEndEpochDay = snoozed,
                nextRenewalEpochDay = snoozed,
                updatedAtEpochMillis = nowMillis,
            )
        } else {
            val snoozed = LocalDate.ofEpochDay(subscription.nextRenewalEpochDay).plusDays(safeDays).toEpochDay()
            subscription.copy(
                nextRenewalEpochDay = snoozed,
                updatedAtEpochMillis = nowMillis,
            )
        }
    }
}
