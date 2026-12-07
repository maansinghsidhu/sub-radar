package io.appfactory.subradar.domain.engine

import io.appfactory.subradar.domain.model.FxRateEntry
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/**
 * Offline multi-currency FX normalizer and tabular formatter.
 */
object CurrencyNormalizer {
    private val zeroDecimalCurrencies = setOf("JPY", "KRW")

    val defaultRates: List<FxRateEntry> =
        listOf(
            FxRateEntry("USD", "US Dollar", "$", 1.0),
            FxRateEntry("EUR", "Euro", "€", 0.92),
            FxRateEntry("GBP", "British Pound", "£", 0.79),
            FxRateEntry("CAD", "Canadian Dollar", "CA$", 1.38),
            FxRateEntry("AUD", "Australian Dollar", "A$", 1.53),
            FxRateEntry("JPY", "Japanese Yen", "¥", 152.0),
            FxRateEntry("INR", "Indian Rupee", "₹", 84.2),
            FxRateEntry("CHF", "Swiss Franc", "CHF ", 0.88),
            FxRateEntry("SEK", "Swedish Krona", "kr ", 10.6),
            FxRateEntry("BRL", "Brazilian Real", "R$", 5.75),
            FxRateEntry("MXN", "Mexican Peso", "MX$", 20.1),
            FxRateEntry("KRW", "South Korean Won", "₩", 1385.0),
        )

    fun defaultRateMap(): Map<String, FxRateEntry> = defaultRates.associateBy { it.currencyCode }

    fun prioritizedRates(rates: Map<String, FxRateEntry>): List<FxRateEntry> = rates.values.sortedWith(
        compareBy<FxRateEntry>(
            {
                when (it.currencyCode) {
                    "USD" -> 0
                    "EUR" -> 1
                    "GBP" -> 2
                    else -> 3
                }
            },
            { it.currencyCode },
        ),
    )

    fun roundCurrency(value: Double): Double = if (!value.isFinite()) {
        0.0
    } else {
        BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    fun convert(amount: Double, fromCurrency: String, toCurrency: String, rates: Map<String, FxRateEntry>): Double {
        val fromCode = fromCurrency.uppercase(Locale.US)
        val toCode = toCurrency.uppercase(Locale.US)
        val fallback = defaultRateMap()
        val fromRate = rates[fromCode]?.unitsPerUsd ?: fallback[fromCode]?.unitsPerUsd ?: 1.0
        val toRate = rates[toCode]?.unitsPerUsd ?: fallback[toCode]?.unitsPerUsd ?: 1.0
        val converted =
            if (fromCode == toCode || fromRate <= 0.0 || toRate <= 0.0) {
                amount
            } else {
                (amount / fromRate) * toRate
            }
        return roundCurrency(converted)
    }

    /**
     * Returns how many units of [targetCurrency] equal 1 unit of [baseCurrency].
     */
    fun relativeRate(baseCurrency: String, targetCurrency: String, rates: Map<String, FxRateEntry>): Double =
        convert(1.0, baseCurrency, targetCurrency, rates)

    /**
     * Updates [targetCurrency]'s `unitsPerUsd` given a user-edited rate expressed as:
     * `1 USD = unitsPerUsd` OR `1 targetCurrency = baseUnitsPerTarget` in [baseCurrency].
     */
    fun computeUnitsPerUsdFromBaseQuote(
        targetCurrency: String,
        baseCurrency: String,
        targetUnitsPerBase: Double,
        rates: Map<String, FxRateEntry>,
    ): Double {
        val safeQuote = if (targetUnitsPerBase > 0.0) targetUnitsPerBase else 1.0
        val fallback = defaultRateMap()
        val basePerUsd = rates[baseCurrency]?.unitsPerUsd ?: fallback[baseCurrency]?.unitsPerUsd ?: 1.0
        return if (targetCurrency.equals("USD", ignoreCase = true)) {
            1.0
        } else {
            basePerUsd * safeQuote
        }
    }

    fun symbolFor(currencyCode: String, rates: Map<String, FxRateEntry> = emptyMap()): String {
        val code = currencyCode.uppercase(Locale.US)
        return rates[code]?.symbol ?: defaultRateMap()[code]?.symbol ?: "$code "
    }

    fun formatMoney(amount: Double, currencyCode: String, rates: Map<String, FxRateEntry> = emptyMap()): String {
        val code = currencyCode.uppercase(Locale.US)
        val symbol = symbolFor(code, rates)
        val isNegative = amount < 0.0
        val absolute = abs(amount)
        val pattern = if (code in zeroDecimalCurrencies) "#,##0" else "#,##0.00"
        val formatter = DecimalFormat(pattern, DecimalFormatSymbols(Locale.US))
        val formattedNumber = formatter.format(absolute)
        return if (isNegative) "-$symbol$formattedNumber" else "$symbol$formattedNumber"
    }
}
