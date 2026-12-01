package io.appfactory.subradar.ui.screens.settings

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.domain.engine.BackupReportFormatter
import io.appfactory.subradar.domain.model.DarkModePreference
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.platform.AccountState
import io.appfactory.subradar.platform.AppTier
import io.appfactory.subradar.platform.DistributionInfo
import io.appfactory.subradar.platform.ExportManager
import io.appfactory.subradar.platform.RenewalNotificationHelper
import io.appfactory.subradar.ui.components.MetricPill
import io.appfactory.subradar.ui.components.SwissLedgerCard
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubRadarUiState
import io.appfactory.subradar.ui.theme.LocalSubRadarAccents
import io.appfactory.subradar.ui.theme.tabular

@Composable
fun SettingsScreen(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit, modifier: Modifier = Modifier) {
    var showTierComparison by rememberSaveable { mutableStateOf(false) }
    var editingFxRate by remember { mutableStateOf<FxRateEntry?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "tier_switcher") {
            TierPreviewCard(
                state = state,
                onToggleTier = { checked ->
                    val next = if (checked) AppTier.PRO else AppTier.FREE
                    onAction(SubRadarAction.SetPreviewTier(next))
                },
                onOpenComparison = { showTierComparison = true },
            )
        }
        item(key = "currency_fx") {
            CurrencyAndFxCard(
                baseCurrency = state.preferences.baseCurrencyCode,
                fxRates = state.fxRates,
                onSelectBase = { onAction(SubRadarAction.SetBaseCurrency(it)) },
                onEditFx = { editingFxRate = it },
                onResetFx = { onAction(SubRadarAction.ResetFxRates) },
            )
        }
        item(key = "alerts_superpowers") {
            AlertsAndSuperpowersCard(state = state, onAction = onAction)
        }
        item(key = "appearance") {
            AppearanceSettingsCard(state = state, onAction = onAction)
        }
        item(key = "account_and_data") {
            AccountAndDataCard(state = state, onAction = onAction)
        }
    }

    if (showTierComparison) {
        TierComparisonDialog(onDismiss = { showTierComparison = false })
    }
    editingFxRate?.let { entry ->
        EditFxRateDialog(
            entry = entry,
            onDismiss = { editingFxRate = null },
            onSave = { newRate ->
                onAction(SubRadarAction.UpdateFxRate(entry.currencyCode, newRate))
                editingFxRate = null
            },
        )
    }
}

@Composable
private fun TierPreviewCard(state: SubRadarUiState, onToggleTier: (Boolean) -> Unit, onOpenComparison: () -> Unit) {
    val accents = LocalSubRadarAccents.current
    val isPro = state.appTier == AppTier.PRO
    SwissLedgerCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (isPro) accents.mint else accents.hairline,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("SUBRADAR TIER PREVIEW", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    MetricPill(
                        text = if (isPro) "PRO PREVIEW UNLOCKED" else "FREE TIER ACTIVE",
                        container = if (isPro) accents.mintContainer else MaterialTheme.colorScheme.primaryContainer,
                        content = if (isPro) accents.onMintContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Switch(
                    checked = isPro,
                    onCheckedChange = onToggleTier,
                    modifier = Modifier.testTag("pro_preview_switch"),
                )
            }
            Text(
                text =
                "Toggle between Free and Pro Preview locally (zero billing enabled) to test " +
                    "Savings Simulator, Price-Hike Tracker, Seat Splitter & AES-256 Vault.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = onOpenComparison,
                modifier = Modifier.testTag("btn_compare_tiers"),
            ) {
                Text("Compare Free vs Pro Features")
            }
        }
    }
}

@Composable
private fun CurrencyAndFxCard(
    baseCurrency: String,
    fxRates: Map<String, FxRateEntry>,
    onSelectBase: (String) -> Unit,
    onEditFx: (FxRateEntry) -> Unit,
    onResetFx: () -> Unit,
) {
    val sortedRates = fxRates.values.sortedBy { it.currencyCode }
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("BASE CURRENCY & OFFLINE FX", style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = onResetFx) { Text("Reset FX") }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(sortedRates, key = { it.currencyCode }) { entry ->
                    FilterChip(
                        selected = entry.currencyCode == baseCurrency,
                        onClick = { onSelectBase(entry.currencyCode) },
                        label = { Text("${entry.currencyCode} (${entry.symbol.trim()})") },
                    )
                }
            }
            Text(
                text = "Tap any rate below to edit its offline USD exchange quote:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(sortedRates.filter { it.currencyCode != "USD" }, key = { "fx_${it.currencyCode}" }) { entry ->
                    OutlinedButton(onClick = { onEditFx(entry) }) {
                        Text(
                            text = "${entry.currencyCode}: ${entry.unitsPerUsd}",
                            style = MaterialTheme.typography.labelLarge.tabular(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertsAndSuperpowersCard(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit) {
    val context = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            onAction(SubRadarAction.TriggerAlertEvaluationNow)
        }

    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ALERTS, WIDGET & SHORTCUTS", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Pre-renewal notifications", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = state.preferences.notificationsEnabled,
                    onCheckedChange = { onAction(SubRadarAction.SetNotificationsEnabled(it)) },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Default alert lead time", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(1, 3, 7).forEach { days ->
                        FilterChip(
                            selected = state.preferences.defaultReminderDays == days,
                            onClick = { onAction(SubRadarAction.SetDefaultReminderDays(days)) },
                            label = { Text("${days}d") },
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !RenewalNotificationHelper.canPostNotifications(context)
                    ) {
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onAction(SubRadarAction.TriggerAlertEvaluationNow)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Run Renewal Alert Check Now")
            }
            Text(
                text =
                "Native Extras: Pin the SubRadar 7-Day Glance Widget to your home screen, " +
                    "or long-press the app icon for Add Trial / Add Subscription shortcuts.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSettingsCard(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit) {
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("APPEARANCE & TACTILE FEEL", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DarkModePreference.entries.forEach { mode ->
                    FilterChip(
                        selected = state.preferences.darkModePreference == mode,
                        onClick = { onAction(SubRadarAction.SetDarkMode(mode)) },
                        label = { Text(mode.label) },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Material You dynamic color", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = state.preferences.dynamicColorEnabled,
                    onCheckedChange = { onAction(SubRadarAction.SetDynamicColor(it)) },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Tactile haptics on swipe", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = state.preferences.hapticsEnabled,
                    onCheckedChange = { onAction(SubRadarAction.SetHapticsEnabled(it)) },
                )
            }
        }
    }
}

@Composable
private fun AccountAndDataCard(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit) {
    val context = LocalContext.current
    val activity = context as? Activity
    val accents = LocalSubRadarAccents.current

    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("OFFLINE DATA & OPTIONAL SYNC", style = MaterialTheme.typography.labelMedium)
            Text(
                text = "Distribution: ${DistributionInfo.CHANNEL} · Zero bank logins",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (val acct = state.accountState) {
                AccountState.SignedOut -> {
                    OutlinedButton(
                        onClick = { onAction(SubRadarAction.SignInOptionalAccount(activity)) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Optional Profile Preview Sign-In")
                    }
                }
                is AccountState.SignedIn -> {
                    Text(
                        text = "Signed in: ${acct.displayName} (${acct.provider})",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TextButton(onClick = { onAction(SubRadarAction.SignOutOptionalAccount) }) {
                        Text("Sign Out")
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val csv =
                            BackupReportFormatter.subscriptionsToCsv(
                                state.subscriptions,
                                state.preferences.baseCurrencyCode,
                                state.fxRates,
                            )
                        val file = ExportManager.writeTextExport(context, "subradar-subscriptions.csv", csv)
                        ExportManager.shareFile(context, file, "text/csv", "Export Subscriptions CSV")
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Export CSV")
                }
                OutlinedButton(
                    onClick = { onAction(SubRadarAction.ResetDemoCatalog) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Reset Demo")
                }
            }
            TextButton(onClick = { onAction(SubRadarAction.ClearAllSubscriptions) }) {
                Text("Clear All Subscriptions", color = accents.vermilion)
            }
        }
    }
}

@Composable
private fun TierComparisonDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Free vs Pro Preview") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("FREE (100% Offline, Unlimited):", style = MaterialTheme.typography.titleSmall)
                Text(
                    "• Unlimited subscriptions, recurring bills & free trials\n" +
                        "• Burn-rate KPIs & 30-day renewal calendar strip\n" +
                        "• Multi-currency FX normalizer + CSV export\n" +
                        "• Glance Widget, App Shortcuts & alert actions",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text("PRO (Included in Preview Toggle):", style = MaterialTheme.typography.titleSmall)
                Text(
                    "• What-If Annual Billing & Cancellation Simulator\n" +
                        "• Price-Hike History & Cumulative Inflation % Tracker\n" +
                        "• Household & Shared-Plan Seat Splitter\n" +
                        "• AES-256-GCM Encrypted Vault & Annual Expense PDF",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun EditFxRateDialog(entry: FxRateEntry, onDismiss: () -> Unit, onSave: (Double) -> Unit) {
    var rateText by remember(entry.currencyCode) { mutableStateOf(entry.unitsPerUsd.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit ${entry.currencyCode} Offline Rate") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Units of ${entry.displayName} per 1.00 USD:", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = rateText.toDoubleOrNull()
                    if (parsed != null && parsed.isFinite() && parsed > 0.0) onSave(parsed)
                },
            ) {
                Text("Save Rate")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
