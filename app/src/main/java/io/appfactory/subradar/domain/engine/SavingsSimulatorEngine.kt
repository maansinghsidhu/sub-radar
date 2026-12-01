package io.appfactory.subradar.domain.engine

import io.appfactory.subradar.domain.model.AnnualSwitchCandidate
import io.appfactory.subradar.domain.model.BillingCycle
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.SavingsSimulationResult
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import kotlin.math.max

data class SimulationScenario(
    val cancelledIds: Set<String> = emptySet(),
    val switchedToAnnualIds: Set<String> = emptySet(),
    val assumedAnnualDiscountPercent: Double = SavingsSimulatorEngine.DEFAULT_ANNUAL_DISCOUNT_PERCENT,
)

/**
 * Pro 'What-If' Annual Savings Simulator:
 * Evaluates cancelling selected subscriptions and switching eligible recurring services to annual billing.
 */
object SavingsSimulatorEngine {
    const val DEFAULT_ANNUAL_DISCOUNT_PERCENT = 16.67
    private const val MONTHS_IN_YEAR = 12.0

    fun simulate(
        subscriptions: List<SubscriptionRecord>,
        scenario: SimulationScenario,
        baseCurrencyCode: String,
        rates: Map<String, FxRateEntry>,
    ): SavingsSimulationResult {
        val activePool =
            subscriptions.filter {
                it.status == SubscriptionStatus.ACTIVE || it.status == SubscriptionStatus.FREE_TRIAL
            }
        val baselineAnnual =
            CurrencyNormalizer.roundCurrency(
                activePool.sumOf { BurnRateAnalyzer.annualBaseAmount(it, baseCurrencyCode, rates) },
            )
        val baselineMonthly = CurrencyNormalizer.roundCurrency(baselineAnnual / MONTHS_IN_YEAR)

        val candidates =
            activePool.mapNotNull { sub ->
                buildSwitchCandidate(sub, baseCurrencyCode, rates, scenario.assumedAnnualDiscountPercent)
            }
        val candidateMap = candidates.associateBy { it.subscription.id }

        val simulatedAnnual =
            CurrencyNormalizer.roundCurrency(
                activePool.sumOf { sub ->
                    when {
                        sub.id in scenario.cancelledIds -> 0.0
                        sub.id in scenario.switchedToAnnualIds -> {
                            candidateMap[sub.id]?.estimatedAnnualPlanBaseCost
                                ?: BurnRateAnalyzer.annualBaseAmount(sub, baseCurrencyCode, rates)
                        }
                        else -> BurnRateAnalyzer.annualBaseAmount(sub, baseCurrencyCode, rates)
                    }
                },
            )
        val simulatedMonthly = CurrencyNormalizer.roundCurrency(simulatedAnnual / MONTHS_IN_YEAR)
        val annualSavings = CurrencyNormalizer.roundCurrency(max(0.0, baselineAnnual - simulatedAnnual))
        val monthlySavings = CurrencyNormalizer.roundCurrency(max(0.0, baselineMonthly - simulatedMonthly))
        val savingsPct =
            if (baselineAnnual > 0.0) {
                CurrencyNormalizer.roundCurrency((annualSavings / baselineAnnual) * 100.0)
            } else {
                0.0
            }

        return SavingsSimulationResult(
            baseCurrencyCode = baseCurrencyCode,
            baselineMonthlyBurn = baselineMonthly,
            baselineAnnualBurn = baselineAnnual,
            simulatedMonthlyBurn = simulatedMonthly,
            simulatedAnnualBurn = simulatedAnnual,
            monthlySavings = monthlySavings,
            annualSavings = annualSavings,
            savingsPercent = savingsPct,
            switchCandidates = candidates.sortedByDescending { it.annualSavingsBase },
        )
    }

    private fun buildSwitchCandidate(
        subscription: SubscriptionRecord,
        baseCurrencyCode: String,
        rates: Map<String, FxRateEntry>,
        assumedAnnualDiscountPercent: Double,
    ): AnnualSwitchCandidate? {
        val currentAnnual = BurnRateAnalyzer.annualBaseAmount(subscription, baseCurrencyCode, rates)
        if (subscription.billingCycle == BillingCycle.YEARLY || currentAnnual <= 0.0) {
            return null
        }

        val explicitAnnualNative = subscription.annualDiscountAmount
        val usesExplicit = explicitAnnualNative != null && explicitAnnualNative > 0.0
        val estimatedAnnual =
            if (usesExplicit) {
                CurrencyNormalizer.convert(
                    amount = explicitAnnualNative!!,
                    fromCurrency = subscription.currencyCode,
                    toCurrency = baseCurrencyCode,
                    rates = rates,
                )
            } else {
                val clampedDiscount = assumedAnnualDiscountPercent.coerceIn(0.0, 80.0)
                CurrencyNormalizer.roundCurrency(currentAnnual * (1.0 - clampedDiscount / 100.0))
            }

        val savings = CurrencyNormalizer.roundCurrency(max(0.0, currentAnnual - estimatedAnnual))
        return if (savings <= 0.0) {
            null
        } else {
            val pct = CurrencyNormalizer.roundCurrency((savings / currentAnnual) * 100.0)
            AnnualSwitchCandidate(
                subscription = subscription,
                currentAnnualBaseCost = currentAnnual,
                estimatedAnnualPlanBaseCost = estimatedAnnual,
                annualSavingsBase = savings,
                savingsPercent = pct,
                usesExplicitAnnualPrice = usesExplicit,
            )
        }
    }
}
