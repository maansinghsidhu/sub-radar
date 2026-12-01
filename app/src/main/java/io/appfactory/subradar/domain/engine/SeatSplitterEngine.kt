package io.appfactory.subradar.domain.engine

import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.MemberShareDetail
import io.appfactory.subradar.domain.model.SeatAllocation
import io.appfactory.subradar.domain.model.SeatSplitBreakdown
import io.appfactory.subradar.domain.model.SubscriptionRecord
import kotlin.math.max

/**
 * Pro Household & Shared-Plan Seat Splitter: calculates per-member cycle and monthly obligations.
 */
object SeatSplitterEngine {
    fun calculate(
        subscription: SubscriptionRecord,
        allocations: List<SeatAllocation>,
        baseCurrencyCode: String,
        rates: Map<String, FxRateEntry>,
    ): SeatSplitBreakdown {
        val subAllocations = allocations.filter { it.subscriptionId == subscription.id }
        val cycleBase =
            CurrencyNormalizer.convert(
                amount = subscription.amount,
                fromCurrency = subscription.currencyCode,
                toCurrency = baseCurrencyCode,
                rates = rates,
            )
        val monthlyBase = BurnRateAnalyzer.monthlyBaseAmount(subscription, baseCurrencyCode, rates)
        val totalPlanSeats = max(1, subscription.sharedSeats)
        val allocatedSeatCount = subAllocations.sumOf { max(1, it.seatCount) }
        val denominatorSeats = max(totalPlanSeats, allocatedSeatCount)

        val memberDetails =
            subAllocations.map { alloc ->
                val sharePct =
                    alloc.customSharePercent?.coerceIn(0.0, 100.0)
                        ?: ((max(1, alloc.seatCount).toDouble() / denominatorSeats.toDouble()) * 100.0)
                val ratio = sharePct / 100.0
                MemberShareDetail(
                    allocation = alloc,
                    sharePercent = RecurrenceEngine.roundCurrency(sharePct),
                    cycleAmountBase = RecurrenceEngine.roundCurrency(cycleBase * ratio),
                    monthlyAmountBase = RecurrenceEngine.roundCurrency(monthlyBase * ratio),
                )
            }

        val assignedMonthly = memberDetails.sumOf { it.monthlyAmountBase }
        val ownerMonthly = RecurrenceEngine.roundCurrency(max(0.0, monthlyBase - assignedMonthly))
        val unsettledCycle =
            RecurrenceEngine.roundCurrency(
                memberDetails.filter { !it.allocation.isSettledForCurrentCycle }.sumOf { it.cycleAmountBase },
            )

        return SeatSplitBreakdown(
            subscriptionId = subscription.id,
            baseCurrencyCode = baseCurrencyCode,
            totalCycleBaseCost = cycleBase,
            totalMonthlyBaseCost = monthlyBase,
            totalAllocatedSeats = allocatedSeatCount,
            ownerSeatsRemaining = max(0, totalPlanSeats - allocatedSeatCount),
            ownerMonthlyShareBase = ownerMonthly,
            memberShares = memberDetails,
            unsettledCycleBaseTotal = unsettledCycle,
        )
    }
}
