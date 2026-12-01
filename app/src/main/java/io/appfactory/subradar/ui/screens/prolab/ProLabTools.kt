package io.appfactory.subradar.ui.screens.prolab

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.domain.engine.BackupReportFormatter
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.model.AnnualExpenseReport
import io.appfactory.subradar.domain.model.AnnualSwitchCandidate
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.MemberShareDetail
import io.appfactory.subradar.domain.model.SavingsSimulationResult
import io.appfactory.subradar.domain.model.SeatSplitBreakdown
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import io.appfactory.subradar.platform.ExportManager
import io.appfactory.subradar.ui.components.MetricPill
import io.appfactory.subradar.ui.components.SwissLedgerCard
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubRadarUiState
import io.appfactory.subradar.ui.theme.LocalSubRadarAccents
import io.appfactory.subradar.ui.theme.tabular
import java.time.LocalDate

@Composable
fun SavingsSimulatorSection(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit) {
    val activeSubs =
        state.subscriptions.filter {
            it.status == SubscriptionStatus.ACTIVE || it.status == SubscriptionStatus.FREE_TRIAL
        }
    val switchMap = state.simulationResult.switchCandidates.associateBy { it.subscription.id }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SimulatorSummaryCard(
            sim = state.simulationResult,
            baseCurrency = state.preferences.baseCurrencyCode,
            rates = state.fxRates,
            assumedDiscountPercent = state.simulationScenario.assumedAnnualDiscountPercent,
            onAction = onAction,
        )
        activeSubs.forEach { sub ->
            SimulatorSubscriptionRow(
                sub = sub,
                baseCurrency = state.preferences.baseCurrencyCode,
                rates = state.fxRates,
                cancelChecked = sub.id in state.simulationScenario.cancelledIds,
                annualChecked = sub.id in state.simulationScenario.switchedToAnnualIds,
                candidate = switchMap[sub.id],
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun SimulatorSummaryCard(
    sim: SavingsSimulationResult,
    baseCurrency: String,
    rates: Map<String, FxRateEntry>,
    assumedDiscountPercent: Double,
    onAction: (SubRadarAction) -> Unit,
) {
    val accents = LocalSubRadarAccents.current
    val discountPct = assumedDiscountPercent.toInt()
    SwissLedgerCard(
        modifier = Modifier.fillMaxWidth().testTag("pro_savings_simulator"),
        borderColor = accents.mint,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("WHAT-IF ANNUAL SAVINGS", style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = { onAction(SubRadarAction.ResetSimulation) }) {
                    Text("Reset")
                }
            }
            AnimatedContent(targetState = sim.annualSavings, label = "sim_savings_roll") { savings ->
                Text(
                    text = "${CurrencyNormalizer.formatMoney(savings, baseCurrency, rates)}/yr saved",
                    style = MaterialTheme.typography.headlineMedium.tabular(),
                    color = accents.mint,
                    modifier = Modifier.testTag("sim_annual_savings_text"),
                )
            }
            val newAnnual = CurrencyNormalizer.formatMoney(sim.simulatedAnnualBurn, baseCurrency, rates)
            val oldAnnual = CurrencyNormalizer.formatMoney(sim.baselineAnnualBurn, baseCurrency, rates)
            Text(
                text = "Projected annual burn: $newAnnual (from $oldAnnual · -${sim.savingsPercent}%)",
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Assumed annual billing discount: $discountPct%",
                style = MaterialTheme.typography.labelSmall.tabular(),
            )
            Slider(
                value = assumedDiscountPercent.toFloat(),
                onValueChange = { onAction(SubRadarAction.UpdateAssumedDiscount(it.toDouble())) },
                valueRange = 5f..45f,
            )
        }
    }
}

@Composable
private fun SimulatorSubscriptionRow(
    sub: SubscriptionRecord,
    baseCurrency: String,
    rates: Map<String, FxRateEntry>,
    cancelChecked: Boolean,
    annualChecked: Boolean,
    candidate: AnnualSwitchCandidate?,
    onAction: (SubRadarAction) -> Unit,
) {
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(sub.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text =
                    CurrencyNormalizer.formatMoney(sub.amount, sub.currencyCode, rates) +
                        sub.billingCycle.shortLabel,
                    style = MaterialTheme.typography.bodyMedium.tabular(),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = cancelChecked,
                    onCheckedChange = { onAction(SubRadarAction.ToggleSimulateCancel(sub.id)) },
                    modifier = Modifier.testTag("sim_cancel_${sub.id}"),
                )
                Text("Simulate cancel", style = MaterialTheme.typography.bodySmall)
                if (candidate != null && !cancelChecked) {
                    Spacer(modifier = Modifier.weight(1f))
                    Checkbox(
                        checked = annualChecked,
                        onCheckedChange = { onAction(SubRadarAction.ToggleSimulateAnnualSwitch(sub.id)) },
                        modifier = Modifier.testTag("sim_annual_${sub.id}"),
                    )
                    val saveStr = CurrencyNormalizer.formatMoney(candidate.annualSavingsBase, baseCurrency, rates)
                    Text("Annual (-$saveStr)", style = MaterialTheme.typography.bodySmall.tabular())
                }
            }
        }
    }
}

@Composable
fun PriceHikeLeaderboardSection(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit) {
    val accents = LocalSubRadarAccents.current
    val ranked =
        state.subscriptions
            .mapNotNull { sub ->
                val summary = state.priceHikeSummaries[sub.id] ?: return@mapNotNull null
                Pair(sub, summary)
            }
            .sortedByDescending { it.second.cumulativeInflationPercent }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "CUMULATIVE PRICE-HIKE TRACKER",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (ranked.isEmpty()) {
            SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No subscriptions tracked yet. Price changes are logged automatically when you edit a plan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
        ranked.forEach { (sub, summary) ->
            val hasHike = summary.cumulativeInflationPercent > 0.0
            SwissLedgerCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onAction(SubRadarAction.OpenDetail(sub.id)) },
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(sub.name, style = MaterialTheme.typography.titleMedium)
                        MetricPill(
                            text = if (hasHike) "+${summary.cumulativeInflationPercent}%" else "0% CHANGE",
                            container = if (hasHike) accents.amberContainer else accents.mintContainer,
                            content = if (hasHike) accents.onAmberContainer else accents.onMintContainer,
                        )
                    }
                    val baseStr = CurrencyNormalizer.formatMoney(summary.baselineAmount, summary.currencyCode)
                    val curStr = CurrencyNormalizer.formatMoney(summary.currentAmount, summary.currencyCode)
                    Text(
                        text = "Baseline $baseStr -> Current $curStr (${summary.hikeCount} increases logged)",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    summary.chronologicalHistory.forEach { item ->
                        val date = LocalDate.ofEpochDay(item.effectiveEpochDay)
                        Text(
                            text = "• $date: ${item.previousAmount} -> ${item.newAmount} (${item.note})",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SeatSplitterSection(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit) {
    val sharedSubs = state.subscriptions.filter { it.sharedSeats > 1 }.ifEmpty { state.subscriptions }
    val selectedId = state.selectedSeatSubscriptionId ?: sharedSubs.firstOrNull()?.id
    val breakdown = selectedId?.let { state.seatBreakdowns[it] }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sharedSubs, key = { it.id }) { sub ->
                FilterChip(
                    selected = sub.id == selectedId,
                    onClick = { onAction(SubRadarAction.SelectSeatSubscription(sub.id)) },
                    label = { Text("${sub.name} (${sub.sharedSeats}p)") },
                )
            }
        }
        if (breakdown != null) {
            SeatSplitSummaryCard(breakdown = breakdown, rates = state.fxRates)
            breakdown.memberShares.forEach { member ->
                SeatMemberRowCard(
                    member = member,
                    baseCurrency = breakdown.baseCurrencyCode,
                    rates = state.fxRates,
                    onAction = onAction,
                )
            }
            AddSeatMemberCard(selectedSubId = breakdown.subscriptionId, onAction = onAction)
        } else {
            SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Add a subscription first to split household or family plan seats.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
    }
}

@Composable
private fun SeatSplitSummaryCard(breakdown: SeatSplitBreakdown, rates: Map<String, FxRateEntry>) {
    val accents = LocalSubRadarAccents.current
    val base = breakdown.baseCurrencyCode
    val totalMo = CurrencyNormalizer.formatMoney(breakdown.totalMonthlyBaseCost, base, rates)
    val ownerMo = CurrencyNormalizer.formatMoney(breakdown.ownerMonthlyShareBase, base, rates)
    val unsettled = CurrencyNormalizer.formatMoney(breakdown.unsettledCycleBaseTotal, base, rates)

    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("PLAN COST SPLIT", style = MaterialTheme.typography.labelMedium)
            Text(
                text = "Total: $totalMo/mo · Your share (${breakdown.ownerSeatsRemaining} seat): $ownerMo/mo",
                style = MaterialTheme.typography.bodyMedium.tabular(),
            )
            Text(
                text = "Unsettled cycle balance owed to you: $unsettled",
                style = MaterialTheme.typography.titleSmall.tabular(),
                color = if (breakdown.unsettledCycleBaseTotal > 0.0) accents.amber else accents.mint,
            )
        }
    }
}

@Composable
private fun SeatMemberRowCard(
    member: MemberShareDetail,
    baseCurrency: String,
    rates: Map<String, FxRateEntry>,
    onAction: (SubRadarAction) -> Unit,
) {
    val accents = LocalSubRadarAccents.current
    val amtStr = CurrencyNormalizer.formatMoney(member.cycleAmountBase, baseCurrency, rates)
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(member.allocation.memberName, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${member.allocation.seatCount} seat(s) · ${member.sharePercent}% · $amtStr/cycle",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilterChip(
                selected = member.allocation.isSettledForCurrentCycle,
                onClick = { onAction(SubRadarAction.ToggleSeatSettled(member.allocation)) },
                label = { Text(if (member.allocation.isSettledForCurrentCycle) "Settled" else "Owed") },
            )
            TextButton(onClick = { onAction(SubRadarAction.DeleteSeatMember(member.allocation.id)) }) {
                Text("Remove", color = accents.vermilion)
            }
        }
    }
}

@Composable
private fun AddSeatMemberCard(selectedSubId: String, onAction: (SubRadarAction) -> Unit) {
    var newMemberName by rememberSaveable { mutableStateOf("") }
    var seatCountText by rememberSaveable { mutableStateOf("1") }
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = newMemberName,
                onValueChange = { newMemberName = it },
                label = { Text("Member Name") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            OutlinedTextField(
                value = seatCountText,
                onValueChange = { seatCountText = it },
                label = { Text("Seats") },
                modifier = Modifier.weight(0.4f),
                singleLine = true,
            )
            Button(
                onClick = {
                    onAction(
                        SubRadarAction.AddSeatMember(
                            subscriptionId = selectedSubId,
                            memberName = newMemberName,
                            seatCount = seatCountText.toIntOrNull() ?: 1,
                        ),
                    )
                    newMemberName = ""
                },
            ) {
                Text("Add")
            }
        }
    }
}

@Composable
fun ReportsAndVaultSection(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AnnualReportExportCard(report = state.annualExpenseReport, rates = state.fxRates)
        EncryptedVaultCard(
            lastVaultExportPreview = state.lastVaultExportPreview,
            onAction = onAction,
        )
    }
}

@Composable
private fun AnnualReportExportCard(report: AnnualExpenseReport, rates: Map<String, FxRateEntry>) {
    val context = LocalContext.current
    val projected =
        CurrencyNormalizer.formatMoney(report.projectedAnnualCommitment, report.baseCurrencyCode, rates)
    val logged =
        CurrencyNormalizer.formatMoney(report.loggedAnnualTotal, report.baseCurrencyCode, rates)

    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${report.reportYear} TAX & EXPENSE REPORT", style = MaterialTheme.typography.labelMedium)
            Text(
                text = "Projected Annual: $projected · Logged Payments (${report.totalPaymentsLogged}): $logged",
                style = MaterialTheme.typography.bodyMedium.tabular(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val csv = BackupReportFormatter.annualReportToCsv(report)
                        val file =
                            ExportManager.writeTextExport(
                                context = context,
                                fileName = "subradar-report-${report.reportYear}.csv",
                                contents = csv,
                            )
                        ExportManager.shareFile(context, file, "text/csv", "Export Annual CSV")
                    },
                ) {
                    Text("Export CSV")
                }
                OutlinedButton(
                    onClick = {
                        val pdf = ExportManager.writeAnnualExpensePdf(context, report, rates)
                        ExportManager.shareFile(context, pdf, "application/pdf", "Export Annual PDF")
                    },
                ) {
                    Text("Export PDF")
                }
            }
        }
    }
}

@Composable
private fun EncryptedVaultCard(lastVaultExportPreview: String?, onAction: (SubRadarAction) -> Unit) {
    val context = LocalContext.current
    var password by rememberSaveable { mutableStateOf("") }
    var restoreJson by rememberSaveable { mutableStateOf("") }

    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("AES-256-GCM ENCRYPTED VAULT", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Vault Password (min 6 chars)") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onAction(
                            SubRadarAction.EncryptVaultBackup(password) { encrypted ->
                                val file =
                                    ExportManager.writeTextExport(
                                        context = context,
                                        fileName = "subradar-backup.vault.json",
                                        contents = encrypted,
                                    )
                                ExportManager.shareFile(
                                    context,
                                    file,
                                    "application/json",
                                    "Save Encrypted Vault",
                                )
                            },
                        )
                    },
                ) {
                    Text("Encrypt & Share Vault")
                }
                if (!lastVaultExportPreview.isNullOrBlank()) {
                    OutlinedButton(onClick = { restoreJson = lastVaultExportPreview }) {
                        Text("Load Preview")
                    }
                }
            }
            OutlinedTextField(
                value = restoreJson,
                onValueChange = { restoreJson = it },
                label = { Text("Paste Encrypted Vault JSON to Restore") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 4,
            )
            OutlinedButton(
                onClick = { onAction(SubRadarAction.RestoreVaultBackup(restoreJson, password)) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Decrypt & Restore Vault")
            }
        }
    }
}
