package io.appfactory.subradar.domain.engine

import io.appfactory.subradar.domain.model.AnnualExpenseReport
import io.appfactory.subradar.domain.model.CategoryAnnualTotal
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.PaymentLogEntry
import io.appfactory.subradar.domain.model.SubscriptionCategory
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import java.time.LocalDate

data class AnnualReportInput(
    val year: Int,
    val subscriptions: List<SubscriptionRecord>,
    val paymentLogs: List<PaymentLogEntry>,
    val baseCurrencyCode: String,
    val rates: Map<String, FxRateEntry>,
    val today: LocalDate,
)

/**
 * Generates RFC-4180 CSV exports and structured annual tax/expense summaries.
 */
object BackupReportFormatter {
    fun buildAnnualExpenseReport(input: AnnualReportInput): AnnualExpenseReport {
        val yearLogs =
            input.paymentLogs
                .filter { LocalDate.ofEpochDay(it.paidEpochDay).year == input.year }
                .sortedByDescending { it.paidEpochDay }

        val activePaid = input.subscriptions.filter { it.status == SubscriptionStatus.ACTIVE }
        val projectedAnnual =
            CurrencyNormalizer.roundCurrency(
                activePaid.sumOf { BurnRateAnalyzer.annualBaseAmount(it, input.baseCurrencyCode, input.rates) },
            )
        val loggedTotal =
            CurrencyNormalizer.roundCurrency(
                yearLogs.sumOf {
                    CurrencyNormalizer.convert(it.amountPaid, it.currencyCode, input.baseCurrencyCode, input.rates)
                },
            )

        val categoryTotals =
            SubscriptionCategory.entries.mapNotNull { category ->
                val catSubs = activePaid.filter { it.category == category }
                val catLogs = yearLogs.filter { it.category == category }
                if (catSubs.isEmpty() && catLogs.isEmpty()) return@mapNotNull null

                val annualized =
                    CurrencyNormalizer.roundCurrency(
                        catSubs.sumOf { BurnRateAnalyzer.annualBaseAmount(it, input.baseCurrencyCode, input.rates) },
                    )
                val logged =
                    CurrencyNormalizer.roundCurrency(
                        catLogs.sumOf {
                            CurrencyNormalizer.convert(
                                it.amountPaid,
                                it.currencyCode,
                                input.baseCurrencyCode,
                                input.rates,
                            )
                        },
                    )
                CategoryAnnualTotal(
                    category = category,
                    annualizedBaseSpend = annualized,
                    loggedPaymentsBaseTotal = logged,
                    paymentCount = catLogs.size,
                )
            }.sortedByDescending { maxOf(it.annualizedBaseSpend, it.loggedPaymentsBaseTotal) }

        return AnnualExpenseReport(
            reportYear = input.year,
            baseCurrencyCode = input.baseCurrencyCode,
            generatedEpochDay = input.today.toEpochDay(),
            loggedAnnualTotal = loggedTotal,
            projectedAnnualCommitment = projectedAnnual,
            totalPaymentsLogged = yearLogs.size,
            activeSubscriptionsCount = activePaid.size,
            categoryTotals = categoryTotals,
            paymentLogs = yearLogs,
        )
    }

    fun subscriptionsToCsv(
        subscriptions: List<SubscriptionRecord>,
        baseCurrencyCode: String,
        rates: Map<String, FxRateEntry>,
    ): String {
        val header =
            "id,name,category,status,amount,currency,billing_cycle,custom_days," +
                "next_renewal_date,trial_end_date,monthly_base_$baseCurrencyCode," +
                "annual_base_$baseCurrencyCode,notes"
        val rows =
            subscriptions.map { sub ->
                val monthly = BurnRateAnalyzer.monthlyBaseAmount(sub, baseCurrencyCode, rates)
                val annual = BurnRateAnalyzer.annualBaseAmount(sub, baseCurrencyCode, rates)
                val dueDate = LocalDate.ofEpochDay(sub.nextRenewalEpochDay).toString()
                val trialDate = sub.trialEndEpochDay?.let { LocalDate.ofEpochDay(it).toString() }.orEmpty()
                listOf(
                    sub.id,
                    sub.name,
                    sub.category.label,
                    sub.status.label,
                    sub.amount.toString(),
                    sub.currencyCode,
                    sub.billingCycle.label,
                    sub.customIntervalDays?.toString().orEmpty(),
                    dueDate,
                    trialDate,
                    monthly.toString(),
                    annual.toString(),
                    sub.notes,
                ).joinToString(",") { escapeCsv(it) }
            }
        return (listOf(header) + rows).joinToString("\n")
    }

    fun annualReportToCsv(report: AnnualExpenseReport): String {
        val lines = mutableListOf<String>()
        lines.add("SubRadar Annual Expense Report,${report.reportYear},${report.baseCurrencyCode}")
        lines.add("Generated,${LocalDate.ofEpochDay(report.generatedEpochDay)}")
        lines.add("Projected Annual Commitment,${report.projectedAnnualCommitment}")
        lines.add("Logged Payments Total,${report.loggedAnnualTotal}")
        lines.add("")
        lines.add("Category,Annualized Commitment,Logged Payments,Payment Count")
        report.categoryTotals.forEach { cat ->
            lines.add(
                listOf(
                    cat.category.label,
                    cat.annualizedBaseSpend.toString(),
                    cat.loggedPaymentsBaseTotal.toString(),
                    cat.paymentCount.toString(),
                ).joinToString(",") { escapeCsv(it) },
            )
        }
        lines.add("")
        lines.add(
            "Paid Date,Subscription,Category,Native Amount,Currency," +
                "Base Amount (${report.baseCurrencyCode}),Trial Conversion,Note",
        )
        report.paymentLogs.forEach { log ->
            lines.add(
                listOf(
                    LocalDate.ofEpochDay(log.paidEpochDay).toString(),
                    log.subscriptionName,
                    log.category.label,
                    log.amountPaid.toString(),
                    log.currencyCode,
                    log.normalizedBaseAmount.toString(),
                    log.wasTrialConversion.toString(),
                    log.note,
                ).joinToString(",") { escapeCsv(it) },
            )
        }
        return lines.joinToString("\n")
    }

    private fun escapeCsv(raw: String): String {
        val sanitized = raw.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        return if (sanitized.contains(',') || sanitized.contains('"') || sanitized.contains('\'')) {
            "\"${sanitized.replace("\"", "\"\"")}\""
        } else {
            sanitized
        }
    }
}
