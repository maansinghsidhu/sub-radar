package io.appfactory.subradar.ui.screens.prolab

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.R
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

private const val MAX_VAULT_INPUT_CHARS = 1_000_000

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
                Text(stringResource(R.string.sim_section_title), style = MaterialTheme.typography.labelMedium)
                TextButton(
                    onClick = { onAction(SubRadarAction.ResetSimulation) },
                    modifier = Modifier.testTag("btn_sim_reset"),
                ) {
                    Text(stringResource(R.string.action_reset))
                }
            }
            AnimatedContent(targetState = sim.annualSavings, label = "sim_savings_roll") { savings ->
                val savedStr = CurrencyNormalizer.formatMoney(savings, baseCurrency, rates)
                Text(
                    text = stringResource(R.string.sim_annual_saved, savedStr),
                    style = MaterialTheme.typography.headlineMedium.tabular(),
                    color = accents.mint,
                    modifier = Modifier.testTag("sim_annual_savings_text"),
                )
            }
            val newAnnual = CurrencyNormalizer.formatMoney(sim.simulatedAnnualBurn, baseCurrency, rates)
            val oldAnnual = CurrencyNormalizer.formatMoney(sim.baselineAnnualBurn, baseCurrency, rates)
            Text(
                text =
                stringResource(
                    R.string.sim_projected_burn,
                    newAnnual,
                    oldAnnual,
                    sim.savingsPercent.toString(),
                ),
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.sim_assumed_discount, discountPct),
                style = MaterialTheme.typography.labelSmall.tabular(),
            )
            Slider(
                value = assumedDiscountPercent.toFloat(),
                onValueChange = { onAction(SubRadarAction.UpdateAssumedDiscount(it.toDouble())) },
                valueRange = 5f..45f,
                modifier = Modifier.testTag("sim_discount_slider"),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
                Text(
                    text = sub.name,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Text(
                    text =
                    CurrencyNormalizer.formatMoney(sub.amount, sub.currencyCode, rates) +
                        stringResource(sub.billingCycle.shortLabelRes),
                    style = MaterialTheme.typography.bodyMedium.tabular(),
                )
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = cancelChecked,
                        onCheckedChange = { onAction(SubRadarAction.ToggleSimulateCancel(sub.id)) },
                        modifier = Modifier.testTag("sim_cancel_${sub.id}"),
                    )
                    Text(stringResource(R.string.sim_simulate_cancel), style = MaterialTheme.typography.bodySmall)
                }
                if (candidate != null && !cancelChecked) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = annualChecked,
                            onCheckedChange = { onAction(SubRadarAction.ToggleSimulateAnnualSwitch(sub.id)) },
                            modifier = Modifier.testTag("sim_annual_${sub.id}"),
                        )
                        val saveStr = CurrencyNormalizer.formatMoney(candidate.annualSavingsBase, baseCurrency, rates)
                        Text(
                            stringResource(R.string.sim_annual_switch, saveStr),
                            style = MaterialTheme.typography.bodySmall.tabular(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PriceHikeLeaderboardSection(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit) {
    val ranked =
        state.subscriptions
            .mapNotNull { sub ->
                val summary = state.priceHikeSummaries[sub.id] ?: return@mapNotNull null
                Pair(sub, summary)
            }
            .sortedByDescending { it.second.cumulativeInflationPercent }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.hike_section_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (ranked.isEmpty()) {
            SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.hike_empty_state),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
        ranked.forEach { (sub, summary) ->
            PriceHikeCard(
                sub = sub,
                summary = summary,
                rates = state.fxRates,
                onOpenDetail = { onAction(SubRadarAction.OpenDetail(sub.id)) },
            )
        }
    }
}

@Composable
private fun PriceHikeCard(
    sub: SubscriptionRecord,
    summary: io.appfactory.subradar.domain.model.PriceHikeSummary,
    rates: Map<String, FxRateEntry>,
    onOpenDetail: () -> Unit,
) {
    val accents = LocalSubRadarAccents.current
    val hasHike = summary.cumulativeInflationPercent > 0.0
    SwissLedgerCard(
        modifier = Modifier.fillMaxWidth().testTag("hike_card_${sub.id}"),
        onClick = onOpenDetail,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    sub.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                MetricPill(
                    text =
                    if (hasHike) {
                        "+${summary.cumulativeInflationPercent}%"
                    } else {
                        stringResource(R.string.hike_zero_change)
                    },
                    container = if (hasHike) accents.amberContainer else accents.mintContainer,
                    content = if (hasHike) accents.onAmberContainer else accents.onMintContainer,
                )
            }
            val baseStr = CurrencyNormalizer.formatMoney(summary.baselineAmount, summary.currencyCode, rates)
            val curStr = CurrencyNormalizer.formatMoney(summary.currentAmount, summary.currencyCode, rates)
            Text(
                text =
                if (summary.hikeCount == 1) {
                    stringResource(R.string.hike_baseline_current_single, baseStr, curStr)
                } else {
                    stringResource(
                        R.string.hike_baseline_current,
                        baseStr,
                        curStr,
                        summary.hikeCount,
                    )
                },
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            summary.chronologicalHistory.forEach { item ->
                val date = LocalDate.ofEpochDay(item.effectiveEpochDay)
                val prev = CurrencyNormalizer.formatMoney(item.previousAmount, item.currencyCode, rates)
                val next = CurrencyNormalizer.formatMoney(item.newAmount, item.currencyCode, rates)
                Text(
                    text = "• $date: $prev -> $next (${item.note})",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                )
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
                    label = { Text(stringResource(R.string.seats_sub_chip, sub.name, sub.sharedSeats)) },
                    modifier = Modifier.testTag("seat_sub_chip_${sub.id}"),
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
                    text = stringResource(R.string.seats_empty_state),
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
            Text(stringResource(R.string.seats_section_title), style = MaterialTheme.typography.labelMedium)
            Text(
                text =
                if (breakdown.ownerSeatsRemaining == 1) {
                    stringResource(
                        R.string.seats_total_and_owner,
                        totalMo,
                        breakdown.ownerSeatsRemaining,
                        ownerMo,
                    )
                } else {
                    stringResource(
                        R.string.seats_total_and_owner_plural,
                        totalMo,
                        breakdown.ownerSeatsRemaining,
                        ownerMo,
                    )
                },
                style = MaterialTheme.typography.bodyMedium.tabular(),
            )
            Text(
                text = stringResource(R.string.seats_unsettled_owed, unsettled),
                style = MaterialTheme.typography.titleSmall.tabular(),
                color = if (breakdown.unsettledCycleBaseTotal > 0.0) accents.amber else accents.mint,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(member.allocation.memberName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text =
                        stringResource(
                            R.string.seats_member_summary,
                            member.allocation.seatCount,
                            member.sharePercent.toString(),
                            amtStr,
                        ),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    FilterChip(
                        selected = member.allocation.isSettledForCurrentCycle,
                        onClick = { onAction(SubRadarAction.ToggleSeatSettled(member.allocation)) },
                        modifier = Modifier.testTag("seat_toggle_${member.allocation.id}"),
                        label = {
                            Text(
                                if (member.allocation.isSettledForCurrentCycle) {
                                    stringResource(R.string.seats_status_settled)
                                } else {
                                    stringResource(R.string.seats_status_owed)
                                },
                            )
                        },
                    )
                    TextButton(
                        onClick = { onAction(SubRadarAction.DeleteSeatMember(member.allocation.id)) },
                        modifier = Modifier.testTag("seat_remove_${member.allocation.id}"),
                    ) {
                        Text(stringResource(R.string.action_remove), color = accents.vermilion)
                    }
                }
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
                label = { Text(stringResource(R.string.seats_member_name_label)) },
                modifier = Modifier.weight(1f).testTag("input_seat_member_name"),
                singleLine = true,
            )
            OutlinedTextField(
                value = seatCountText,
                onValueChange = { seatCountText = it },
                label = { Text(stringResource(R.string.seats_count_label)) },
                modifier = Modifier.weight(0.4f).testTag("input_seat_count"),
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
                modifier = Modifier.testTag("btn_add_seat_member"),
            ) {
                Text(stringResource(R.string.action_add))
            }
        }
    }
}

@Composable
fun ReportsAndVaultSection(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AnnualReportExportCard(report = state.annualExpenseReport, rates = state.fxRates, onAction = onAction)
        EncryptedVaultCard(
            lastVaultExportPreview = state.lastVaultExportPreview,
            onAction = onAction,
        )
    }
}

@Composable
private fun AnnualReportExportCard(
    report: AnnualExpenseReport,
    rates: Map<String, FxRateEntry>,
    onAction: (SubRadarAction) -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val projected =
        CurrencyNormalizer.formatMoney(report.projectedAnnualCommitment, report.baseCurrencyCode, rates)
    val logged =
        CurrencyNormalizer.formatMoney(report.loggedAnnualTotal, report.baseCurrencyCode, rates)

    val csvChooserTitle = stringResource(R.string.share_annual_csv_title)
    val pdfChooserTitle = stringResource(R.string.share_annual_pdf_title)
    val exportErrorMsg = stringResource(R.string.msg_err_export_failed)

    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.reports_section_title, report.reportYear),
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text =
                stringResource(
                    R.string.reports_summary,
                    projected,
                    report.totalPaymentsLogged,
                    logged,
                ),
                style = MaterialTheme.typography.bodyMedium.tabular(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        launchIoExportAndShare(
                            context = context,
                            scope = coroutineScope,
                            mimeType = "text/csv",
                            chooserTitle = csvChooserTitle,
                            errorMsg = exportErrorMsg,
                            onAction = onAction,
                        ) {
                            ExportManager.writeTextExport(
                                context = context,
                                fileName = "subradar-report-${report.reportYear}.csv",
                                contents = BackupReportFormatter.annualReportToCsv(report),
                            )
                        }
                    },
                    modifier = Modifier.testTag("btn_reports_export_csv"),
                ) {
                    Text(stringResource(R.string.action_export_csv))
                }
                OutlinedButton(
                    onClick = {
                        launchIoExportAndShare(
                            context = context,
                            scope = coroutineScope,
                            mimeType = "application/pdf",
                            chooserTitle = pdfChooserTitle,
                            errorMsg = exportErrorMsg,
                            onAction = onAction,
                        ) {
                            ExportManager.writeAnnualExpensePdf(context, report, rates)
                        }
                    },
                    modifier = Modifier.testTag("btn_reports_export_pdf"),
                ) {
                    Text(stringResource(R.string.action_export_pdf))
                }
            }
        }
    }
}

@Composable
private fun EncryptedVaultCard(lastVaultExportPreview: String?, onAction: (SubRadarAction) -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val vaultReadErrorMsg = stringResource(R.string.msg_err_vault_read)
    var password by rememberSaveable { mutableStateOf("") }
    var restoreJson by remember { mutableStateOf("") }
    val pickVaultLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                loadVaultTextFromUri(context, uri, coroutineScope, vaultReadErrorMsg, onAction) { restoreJson = it }
            }
        }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.vault_section_title), style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(R.string.vault_password_label)) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    },
                ),
                modifier = Modifier.fillMaxWidth().testTag("input_vault_password"),
                singleLine = true,
            )
            VaultEncryptAndPreviewRow(
                password = password,
                lastVaultExportPreview = lastVaultExportPreview,
                onLoadPreview = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    restoreJson = it
                },
                onAction = onAction,
            )
            OutlinedButton(
                onClick = { pickVaultLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                modifier = Modifier.fillMaxWidth().testTag("btn_pick_vault_file"),
            ) {
                Text(stringResource(R.string.action_pick_vault_file))
            }
            OutlinedTextField(
                value = restoreJson,
                onValueChange = { restoreJson = it.take(MAX_VAULT_INPUT_CHARS) },
                label = { Text(stringResource(R.string.vault_restore_json_label)) },
                modifier = Modifier.fillMaxWidth().testTag("input_vault_restore_json"),
                maxLines = 4,
            )
            OutlinedButton(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onAction(SubRadarAction.RestoreVaultBackup(restoreJson, password))
                },
                modifier = Modifier.fillMaxWidth().testTag("btn_decrypt_restore_vault"),
            ) {
                Text(stringResource(R.string.action_decrypt_restore_vault))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VaultEncryptAndPreviewRow(
    password: String,
    lastVaultExportPreview: String?,
    onLoadPreview: (String) -> Unit,
    onAction: (SubRadarAction) -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val saveVaultChooserTitle = stringResource(R.string.share_encrypted_vault_title)
    val exportErrorMsg = stringResource(R.string.msg_err_export_failed)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = {
                keyboardController?.hide()
                focusManager.clearFocus()
                onAction(
                    SubRadarAction.EncryptVaultBackup(password) { encrypted ->
                        launchIoExportAndShare(
                            context = context,
                            scope = coroutineScope,
                            mimeType = "application/json",
                            chooserTitle = saveVaultChooserTitle,
                            errorMsg = exportErrorMsg,
                            onAction = onAction,
                        ) {
                            ExportManager.writeTextExport(
                                context = context,
                                fileName = "subradar-backup.vault.json",
                                contents = encrypted,
                            )
                        }
                    },
                )
            },
            modifier = Modifier.testTag("btn_encrypt_vault"),
        ) {
            Text(stringResource(R.string.action_encrypt_share_vault))
        }
        if (!lastVaultExportPreview.isNullOrBlank()) {
            OutlinedButton(
                onClick = { onLoadPreview(lastVaultExportPreview.take(MAX_VAULT_INPUT_CHARS)) },
                modifier = Modifier.testTag("btn_load_vault_preview"),
            ) {
                Text(stringResource(R.string.action_load_preview))
            }
        }
    }
}

@Suppress("LongParameterList")
private fun launchIoExportAndShare(
    context: Context,
    scope: CoroutineScope,
    mimeType: String,
    chooserTitle: String,
    errorMsg: String,
    onAction: (SubRadarAction) -> Unit,
    writer: () -> File,
) {
    scope.launch {
        runCatching { withContext(Dispatchers.IO) { writer() } }
            .onSuccess { file -> ExportManager.shareFile(context, file, mimeType, chooserTitle) }
            .onFailure { onAction(SubRadarAction.ShowStatus(errorMsg)) }
    }
}

@Suppress("LongParameterList")
private fun loadVaultTextFromUri(
    context: Context,
    uri: Uri,
    scope: CoroutineScope,
    readErrorMsg: String,
    onAction: (SubRadarAction) -> Unit,
    onLoaded: (String) -> Unit,
) {
    scope.launch {
        val content =
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                        val buf = CharArray(MAX_VAULT_INPUT_CHARS)
                        val read = reader.read(buf)
                        if (read > 0) String(buf, 0, read) else ""
                    }
                }
            }.getOrNull()
        if (!content.isNullOrBlank()) {
            onLoaded(content)
        } else {
            onAction(SubRadarAction.ShowStatus(readErrorMsg))
        }
    }
}
