package io.appfactory.subradar.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.domain.engine.BurnRateAnalyzer
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.engine.RecurrenceEngine
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.PaymentLogEntry
import io.appfactory.subradar.domain.model.PriceHikeSummary
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import io.appfactory.subradar.platform.AppTier
import io.appfactory.subradar.ui.components.MetricPill
import io.appfactory.subradar.ui.components.SwissLedgerCard
import io.appfactory.subradar.ui.state.ProLabTab
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubRadarDestination
import io.appfactory.subradar.ui.theme.LocalSubRadarAccents
import io.appfactory.subradar.ui.theme.tabular
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
fun SubscriptionDetailSheet(
    subscription: SubscriptionRecord,
    baseCurrencyCode: String,
    rates: Map<String, FxRateEntry>,
    appTier: AppTier,
    priceHikeSummary: PriceHikeSummary?,
    paymentLogs: List<PaymentLogEntry>,
    onAction: (SubRadarAction) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nativeAmount = CurrencyNormalizer.formatMoney(subscription.amount, subscription.currencyCode, rates)
    val monthlyBase =
        CurrencyNormalizer.formatMoney(
            BurnRateAnalyzer.monthlyBaseAmount(subscription, baseCurrencyCode, rates),
            baseCurrencyCode,
            rates,
        )
    val dueDate = RecurrenceEngine.effectiveDueDate(subscription)

    ModalBottomSheet(
        onDismissRequest = { onAction(SubRadarAction.OpenDetail(null)) },
        sheetState = sheetState,
        modifier =
        Modifier
            .semantics { testTagsAsResourceId = true }
            .testTag("subscription_detail_sheet"),
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DetailSummaryAndActions(
                subscription = subscription,
                nativeAmount = nativeAmount,
                monthlyBase = monthlyBase,
                dueDate = dueDate,
                onAction = onAction,
            )

            if (subscription.cancellationChecklist.isNotEmpty()) {
                CancelChecklistCard(steps = subscription.cancellationChecklist)
            }

            PriceHistoryDetailCard(
                appTier = appTier,
                summary = priceHikeSummary,
                onOpenPro = {
                    onAction(SubRadarAction.OpenDetail(null))
                    onAction(SubRadarAction.SelectTab(SubRadarDestination.PRO_LAB))
                    onAction(SubRadarAction.SelectProTab(ProLabTab.INFLATION))
                },
            )

            val subLogs = paymentLogs.filter { it.subscriptionId == subscription.id }.take(5)
            if (subLogs.isNotEmpty()) {
                PaymentHistoryCard(subLogs = subLogs, rates = rates)
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailSummaryAndActions(
    subscription: SubscriptionRecord,
    nativeAmount: String,
    monthlyBase: String,
    dueDate: LocalDate,
    onAction: (SubRadarAction) -> Unit,
) {
    Text(subscription.name, style = MaterialTheme.typography.headlineMedium)
    Text(
        text = "${subscription.category.label} · ${subscription.status.label} · Due $dueDate",
        style = MaterialTheme.typography.bodyMedium.tabular(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("CYCLE CHARGE", style = MaterialTheme.typography.labelSmall)
                Text(
                    "$nativeAmount${subscription.billingCycle.shortLabel}",
                    style = MaterialTheme.typography.titleLarge.tabular(),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("NORMALIZED MONTHLY", style = MaterialTheme.typography.labelSmall)
                Text(
                    "$monthlyBase/mo",
                    style = MaterialTheme.typography.titleLarge.tabular(),
                )
            }
        }
    }

    DetailActionsFlowRow(subscription = subscription, onAction = onAction)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailActionsFlowRow(subscription: SubscriptionRecord, onAction: (SubRadarAction) -> Unit) {
    val accents = LocalSubRadarAccents.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = { onAction(SubRadarAction.MarkPaid(subscription.id)) },
            modifier = Modifier.testTag("detail_mark_paid"),
        ) {
            val label =
                if (subscription.status == SubscriptionStatus.FREE_TRIAL) {
                    "Convert & Mark Paid"
                } else {
                    "Mark Paid"
                }
            Text(label)
        }
        OutlinedButton(
            onClick = { onAction(SubRadarAction.SnoozeSubscription(subscription.id)) },
            modifier = Modifier.testTag("detail_snooze"),
        ) {
            Text("Snooze 24h")
        }
        val toggleTarget =
            if (subscription.status == SubscriptionStatus.PAUSED) {
                SubscriptionStatus.ACTIVE
            } else {
                SubscriptionStatus.PAUSED
            }
        OutlinedButton(
            onClick = { onAction(SubRadarAction.UpdateSubscriptionStatus(subscription.id, toggleTarget)) },
        ) {
            Text(if (subscription.status == SubscriptionStatus.PAUSED) "Resume" else "Pause")
        }
        OutlinedButton(
            onClick = {
                onAction(SubRadarAction.OpenDetail(null))
                onAction(SubRadarAction.OpenEditor(existing = subscription))
            },
        ) {
            Text("Edit")
        }
        TextButton(onClick = { onAction(SubRadarAction.DeleteSubscription(subscription.id)) }) {
            Text("Delete", color = accents.vermilion)
        }
    }
}

@Composable
private fun PaymentHistoryCard(subLogs: List<PaymentLogEntry>, rates: Map<String, FxRateEntry>) {
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("PAYMENT LOG", style = MaterialTheme.typography.labelMedium)
            subLogs.forEach { log ->
                val paidDate = LocalDate.ofEpochDay(log.paidEpochDay)
                val money = CurrencyNormalizer.formatMoney(log.amountPaid, log.currencyCode, rates)
                Text("$paidDate · $money (${log.note})", style = MaterialTheme.typography.bodySmall.tabular())
            }
        }
    }
}

@Composable
private fun CancelChecklistCard(steps: List<String>) {
    val checkedMap = remember { mutableStateMapOf<Int, Boolean>() }
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text("CANCELLATION CHECKLIST", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(6.dp))
            steps.forEachIndexed { index, step ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = checkedMap[index] == true,
                        onCheckedChange = { checkedMap[index] = it },
                    )
                    Text(step, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun PriceHistoryDetailCard(appTier: AppTier, summary: PriceHikeSummary?, onOpenPro: () -> Unit) {
    val accents = LocalSubRadarAccents.current
    if (summary == null || summary.chronologicalHistory.isEmpty()) return

    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("PRICE-HIKE HISTORY", style = MaterialTheme.typography.labelMedium)
                if (appTier == AppTier.PRO) {
                    MetricPill(
                        text = "+${summary.cumulativeInflationPercent}% TOTAL",
                        container = accents.amberContainer,
                        content = accents.onAmberContainer,
                    )
                } else {
                    TextButton(onClick = onOpenPro) {
                        Text("Unlock Pro")
                    }
                }
            }
            if (appTier == AppTier.PRO) {
                summary.chronologicalHistory.forEach { entry ->
                    val date = LocalDate.ofEpochDay(entry.effectiveEpochDay)
                    val prev = CurrencyNormalizer.formatMoney(entry.previousAmount, entry.currencyCode)
                    val next = CurrencyNormalizer.formatMoney(entry.newAmount, entry.currencyCode)
                    Text("$date: $prev -> $next (${entry.note})", style = MaterialTheme.typography.bodySmall.tabular())
                }
            } else {
                Text(
                    text =
                    "${summary.hikeCount} historical price changes recorded. " +
                        "Upgrade to Pro to inspect the full timeline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
