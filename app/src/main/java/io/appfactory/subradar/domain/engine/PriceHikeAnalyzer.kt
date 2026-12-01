package io.appfactory.subradar.domain.engine

import io.appfactory.subradar.domain.model.PriceHikeSummary
import io.appfactory.subradar.domain.model.PriceHistoryEntry
import io.appfactory.subradar.domain.model.SubscriptionRecord

/**
 * Pro Price-Hike History Tracker: computes cumulative inflation % and last change % per service.
 */
object PriceHikeAnalyzer {
    fun summarize(subscription: SubscriptionRecord, historyEntries: List<PriceHistoryEntry>): PriceHikeSummary {
        val chronological =
            historyEntries
                .filter { it.subscriptionId == subscription.id }
                .sortedBy { it.effectiveEpochDay }

        val baseline =
            chronological.firstOrNull()?.previousAmount
                ?: subscription.amount
        val current = subscription.amount
        val cumulativePct =
            if (baseline > 0.0) {
                RecurrenceEngine.roundCurrency(((current - baseline) / baseline) * 100.0)
            } else {
                0.0
            }

        val lastEntry = chronological.lastOrNull()
        val lastPct =
            if (lastEntry != null && lastEntry.previousAmount > 0.0) {
                RecurrenceEngine.roundCurrency(
                    ((lastEntry.newAmount - lastEntry.previousAmount) / lastEntry.previousAmount) * 100.0,
                )
            } else {
                0.0
            }

        val hikeCount = chronological.count { it.newAmount > it.previousAmount }
        return PriceHikeSummary(
            subscriptionId = subscription.id,
            baselineAmount = baseline,
            currentAmount = current,
            currencyCode = subscription.currencyCode,
            cumulativeInflationPercent = cumulativePct,
            lastChangePercent = lastPct,
            hikeCount = hikeCount,
            chronologicalHistory = chronological,
        )
    }
}
