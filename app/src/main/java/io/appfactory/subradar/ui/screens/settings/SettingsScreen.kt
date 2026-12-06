package io.appfactory.subradar.ui.screens.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.BuildConfig
import io.appfactory.subradar.R
import io.appfactory.subradar.domain.engine.BackupReportFormatter
import io.appfactory.subradar.domain.model.DarkModePreference
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.platform.AccountState
import io.appfactory.subradar.platform.AppLocaleManager
import io.appfactory.subradar.platform.AppTier
import io.appfactory.subradar.platform.CloudSyncState
import io.appfactory.subradar.platform.CloudSyncStatus
import io.appfactory.subradar.platform.DistributionInfo
import io.appfactory.subradar.platform.ExportManager
import io.appfactory.subradar.platform.RenewalNotificationHelper
import io.appfactory.subradar.ui.components.MetricPill
import io.appfactory.subradar.ui.components.SwissLedgerCard
import io.appfactory.subradar.ui.state.ProLabTab
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubRadarDestination
import io.appfactory.subradar.ui.state.SubRadarModalScreen
import io.appfactory.subradar.ui.state.SubRadarUiState
import io.appfactory.subradar.ui.theme.LocalSubRadarAccents
import io.appfactory.subradar.ui.theme.tabular
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var editingFxRate by remember { mutableStateOf<FxRateEntry?>(null) }
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    var deleteStep by rememberSaveable { mutableStateOf(0) }
    var pendingDestructive by rememberSaveable { mutableStateOf<PendingDestructiveAction?>(null) }
    var activeLegalDoc by rememberSaveable { mutableStateOf<LegalDocType?>(null) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var developerExpanded by rememberSaveable { mutableStateOf(false) }

    SettingsListContent(
        context = context,
        state = state,
        developerExpanded = developerExpanded,
        onToggleDeveloper = { developerExpanded = !developerExpanded },
        onEditFx = { editingFxRate = it },
        onRequestLogout = { showLogoutConfirm = true },
        onRequestDelete = { deleteStep = 1 },
        onRequestDestructive = { pendingDestructive = it },
        onOpenLegal = { activeLegalDoc = it },
        onOpenLanguagePicker = { showLanguageDialog = true },
        onAction = onAction,
        modifier = modifier,
    )

    SettingsDialogsHost(
        context = context,
        state = state,
        editingFxRate = editingFxRate,
        showLogoutConfirm = showLogoutConfirm,
        deleteStep = deleteStep,
        pendingDestructive = pendingDestructive,
        activeLegalDoc = activeLegalDoc,
        showLanguageDialog = showLanguageDialog,
        onDismissFx = { editingFxRate = null },
        onSaveFx = { code, rate ->
            onAction(SubRadarAction.UpdateFxRate(code, rate))
            editingFxRate = null
        },
        onDismissLogout = { showLogoutConfirm = false },
        onConfirmLogout = {
            showLogoutConfirm = false
            onAction(SubRadarAction.SignOutAccount)
        },
        onUpdateDeleteStep = { deleteStep = it },
        onConfirmDeleteAccount = {
            deleteStep = 0
            onAction(SubRadarAction.ConfirmDeleteAccount)
        },
        onDismissDestructive = { pendingDestructive = null },
        onConfirmDestructive = { action ->
            pendingDestructive = null
            when (action) {
                PendingDestructiveAction.CLEAR_SUBSCRIPTIONS -> onAction(SubRadarAction.ClearAllSubscriptions)
                PendingDestructiveAction.RESET_DEMO -> onAction(SubRadarAction.ResetDemoCatalog)
                PendingDestructiveAction.CLEAR_CACHE -> onAction(SubRadarAction.ClearExportsCache(context))
            }
        },
        onDismissLegal = { activeLegalDoc = null },
        onDismissLanguage = { showLanguageDialog = false },
        onAction = onAction,
    )
}

@Suppress("LongParameterList")
@Composable
private fun SettingsListContent(
    context: Context,
    state: SubRadarUiState,
    developerExpanded: Boolean,
    onToggleDeveloper: () -> Unit,
    onEditFx: (FxRateEntry) -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
    onRequestDestructive: (PendingDestructiveAction) -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onAction: (SubRadarAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    val exportErrorMsg = stringResource(R.string.msg_err_export_failed)
    val shareCsvTitle = stringResource(R.string.share_subscriptions_csv_title)
    val onExportCsv: () -> Unit = {
        launchSubscriptionsCsvExport(context, state, coroutineScope, shareCsvTitle, exportErrorMsg) {
            onAction(SubRadarAction.ShowStatus(it))
        }
    }
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "account_cloud_sync") {
            AccountAndSyncSection(
                state = state,
                onOpenAuth = { onAction(SubRadarAction.OpenModalScreen(SubRadarModalScreen.AUTH)) },
                onSyncNow = { onAction(SubRadarAction.SyncCloudNow) },
                onRequestLogout = onRequestLogout,
                onRequestDeleteAccount = onRequestDelete,
                onOpenVault = {
                    onAction(SubRadarAction.SelectTab(SubRadarDestination.PRO_LAB))
                    onAction(SubRadarAction.SelectProTab(ProLabTab.VAULT))
                },
            )
        }
        item(key = "subscription_plan") {
            SubscriptionPlanCard(
                appTier = state.appTier,
                onManagePlan = { onAction(SubRadarAction.OpenModalScreen(SubRadarModalScreen.SUBSCRIPTION_PLANS)) },
            )
        }
        item(key = "currency_fx") {
            CurrencyAndFxCard(
                baseCurrency = state.preferences.baseCurrencyCode,
                fxRates = state.fxRates,
                onSelectBase = { onAction(SubRadarAction.SetBaseCurrency(it)) },
                onEditFx = onEditFx,
                onResetFx = { onAction(SubRadarAction.ResetFxRates) },
            )
        }
        item(key = "alerts_superpowers") { AlertsAndSuperpowersCard(state = state, onAction = onAction) }
        item(key = "appearance") { AppearanceSettingsCard(state = state, onAction = onAction) }
        item(key = "app_language") { LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker) }
        item(key = "data_privacy") {
            DataAndPrivacyCard(
                state = state,
                onExportCsv = onExportCsv,
                onRequestClearCache = { onRequestDestructive(PendingDestructiveAction.CLEAR_CACHE) },
                onRequestResetDemo = { onRequestDestructive(PendingDestructiveAction.RESET_DEMO) },
                onRequestClearAll = { onRequestDestructive(PendingDestructiveAction.CLEAR_SUBSCRIPTIONS) },
                onOpenLegal = onOpenLegal,
                onOpenOnlinePrivacy = {
                    openExternalUrl(context, PRIVACY_POLICY_HUB_URL) { onAction(SubRadarAction.ShowStatus(it)) }
                },
            )
        }
        item(key = "about_growth") {
            AboutAndGrowthCard(
                onRate = { openPlayListing(context) },
                onShare = { shareSubRadarApp(context) },
                onFeedback = { sendFeedbackEmail(context) },
                onOpenLicenses = { onOpenLegal(LegalDocType.LICENSES) },
            )
        }
        item(key = "developer_preview") {
            DeveloperPreviewSection(
                appTier = state.appTier,
                expanded = developerExpanded,
                onToggleExpanded = onToggleDeveloper,
                onToggleTier = { onAction(SubRadarAction.SetPreviewTier(if (it) AppTier.PRO else AppTier.FREE)) },
            )
        }
    }
}

@Composable
private fun AccountAndSyncSection(
    state: SubRadarUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onOpenVault: () -> Unit,
) {
    val accents = LocalSubRadarAccents.current
    if (!state.authCapabilities.isSignInSupported) {
        SwissLedgerCard(modifier = Modifier.fillMaxWidth().testTag("foss_offline_card"), borderColor = accents.mint) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = accents.mint)
                    Text(
                        stringResource(R.string.settings_foss_card_title),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Text(
                    text = stringResource(R.string.settings_foss_card_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onOpenVault,
                    modifier = Modifier.fillMaxWidth().testTag("btn_open_local_vault"),
                ) {
                    Text(stringResource(R.string.settings_open_local_vault))
                }
            }
        }
        return
    }

    when (val acct = state.accountState) {
        AccountState.SignedOut -> {
            SwissLedgerCard(modifier = Modifier.fillMaxWidth().testTag("account_signed_out_card")) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudSync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            stringResource(R.string.settings_account_card_title),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_account_card_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onOpenAuth,
                        modifier = Modifier.fillMaxWidth().testTag("btn_open_auth"),
                    ) {
                        Text(stringResource(R.string.settings_sign_in_create))
                    }
                }
            }
        }
        is AccountState.SignedIn -> {
            SignedInAccountCard(
                account = acct,
                syncState = state.cloudSyncState,
                isBusy = state.isAuthBusy,
                onSyncNow = onSyncNow,
                onRequestLogout = onRequestLogout,
                onRequestDeleteAccount = onRequestDeleteAccount,
            )
        }
    }
}

@Composable
private fun SignedInAccountCard(
    account: AccountState.SignedIn,
    syncState: CloudSyncState,
    isBusy: Boolean,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    val accents = LocalSubRadarAccents.current
    val isSyncing = syncState.status == CloudSyncStatus.SYNCING

    SwissLedgerCard(modifier = Modifier.fillMaxWidth().testTag("account_signed_in_card")) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SignedInAccountHeader(account = account)
            HorizontalDivider()
            SignedInSyncStatusRow(syncState = syncState)
            Button(
                onClick = onSyncNow,
                enabled = !isSyncing && !isBusy,
                modifier = Modifier.fillMaxWidth().testTag("btn_sync_now"),
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_syncing))
                } else {
                    Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_sync_now))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(
                    onClick = onRequestLogout,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("btn_logout"),
                ) {
                    Text(
                        stringResource(R.string.settings_log_out),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(
                    onClick = onRequestDeleteAccount,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("btn_delete_account"),
                ) {
                    Text(
                        stringResource(R.string.settings_delete_account),
                        color = accents.vermilion,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SignedInAccountHeader(account: AccountState.SignedIn) {
    val initials = computeInitials(account.displayName, account.email)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier =
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.displayName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (account.email.isNotBlank()) {
                Text(
                    text = account.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        MetricPill(
            text = stringResource(account.provider.labelRes).uppercase(),
            container = MaterialTheme.colorScheme.primaryContainer,
            content = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun SignedInSyncStatusRow(syncState: CloudSyncState) {
    val accents = LocalSubRadarAccents.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val lastSyncText =
                syncState.lastSyncedAtMs?.let { ts ->
                    val formatted = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(ts))
                    stringResource(R.string.settings_last_synced, formatted)
                } ?: stringResource(R.string.settings_not_synced)
            Text(lastSyncText, style = MaterialTheme.typography.bodySmall)
            syncState.message?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        MetricPill(
            text = stringResource(syncState.status.labelRes).uppercase(),
            container =
            when (syncState.status) {
                CloudSyncStatus.SYNCED -> accents.mintContainer
                CloudSyncStatus.ERROR -> accents.vermilionContainer
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            },
            content =
            when (syncState.status) {
                CloudSyncStatus.SYNCED -> accents.onMintContainer
                CloudSyncStatus.ERROR -> accents.onVermilionContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun SubscriptionPlanCard(appTier: AppTier, onManagePlan: () -> Unit) {
    val accents = LocalSubRadarAccents.current
    val isPro = appTier == AppTier.PRO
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.settings_plan_title),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                MetricPill(
                    text =
                    if (isPro) {
                        stringResource(R.string.settings_plan_badge_pro)
                    } else {
                        stringResource(R.string.settings_plan_badge_free)
                    },
                    container = if (isPro) accents.mintContainer else MaterialTheme.colorScheme.primaryContainer,
                    content = if (isPro) accents.onMintContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(
                text =
                if (isPro) {
                    stringResource(R.string.settings_plan_desc_pro)
                } else {
                    stringResource(R.string.settings_plan_desc_free)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onManagePlan,
                modifier = Modifier.fillMaxWidth().testTag("btn_manage_subscription"),
            ) {
                Text(
                    stringResource(R.string.settings_manage_plan_compare),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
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
                Text(
                    stringResource(R.string.settings_fx_title),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                TextButton(
                    onClick = onResetFx,
                    modifier = Modifier.testTag("btn_reset_fx"),
                ) { Text(stringResource(R.string.settings_fx_reset)) }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(sortedRates, key = { it.currencyCode }) { entry ->
                    FilterChip(
                        selected = entry.currencyCode == baseCurrency,
                        onClick = { onSelectBase(entry.currencyCode) },
                        label = { Text("${entry.currencyCode} (${entry.symbol.trim()})") },
                        modifier = Modifier.testTag("base_currency_${entry.currencyCode}"),
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_fx_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(sortedRates.filter { it.currencyCode != "USD" }, key = { "fx_${it.currencyCode}" }) { entry ->
                    OutlinedButton(
                        onClick = { onEditFx(entry) },
                        modifier = Modifier.testTag("edit_fx_${entry.currencyCode}"),
                    ) {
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
            Text(stringResource(R.string.settings_alerts_title), style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.settings_pre_renewal_notifs),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = state.preferences.notificationsEnabled,
                    onCheckedChange = { onAction(SubRadarAction.SetNotificationsEnabled(it)) },
                    modifier = Modifier.testTag("switch_notifications"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.settings_alert_lead_time),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(1, 3, 7).forEach { days ->
                        FilterChip(
                            selected = state.preferences.defaultReminderDays == days,
                            onClick = { onAction(SubRadarAction.SetDefaultReminderDays(days)) },
                            label = { Text(stringResource(R.string.editor_days_chip, days)) },
                            modifier = Modifier.testTag("settings_reminder_${days}d"),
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
                modifier = Modifier.fillMaxWidth().testTag("btn_run_alert_check"),
            ) {
                Text(stringResource(R.string.settings_run_alert_check))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSettingsCard(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit) {
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_appearance_title), style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DarkModePreference.entries.forEach { mode ->
                    FilterChip(
                        selected = state.preferences.darkModePreference == mode,
                        onClick = { onAction(SubRadarAction.SetDarkMode(mode)) },
                        label = { Text(stringResource(mode.labelRes)) },
                        modifier = Modifier.testTag("dark_mode_${mode.name}"),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.settings_dynamic_color),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = state.preferences.dynamicColorEnabled,
                    onCheckedChange = { onAction(SubRadarAction.SetDynamicColor(it)) },
                    modifier = Modifier.testTag("switch_dynamic_color"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.settings_haptics_swipe),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = state.preferences.hapticsEnabled,
                    onCheckedChange = { onAction(SubRadarAction.SetHapticsEnabled(it)) },
                    modifier = Modifier.testTag("switch_haptics"),
                )
            }
        }
    }
}

@Composable
private fun LanguageSectionCard(onOpenLanguagePicker: () -> Unit) {
    val context = LocalContext.current
    val currentLanguage =
        AppLocaleManager.displayNameForTag(
            AppLocaleManager.getSelectedLocaleTag(context),
            stringResource(R.string.language_system_default),
        )
    SwissLedgerCard(
        modifier = Modifier.fillMaxWidth().testTag("card_app_language"),
        onClick = onOpenLanguagePicker,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = currentLanguage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_language_change),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun DataAndPrivacyCard(
    state: SubRadarUiState,
    onExportCsv: () -> Unit,
    onRequestClearCache: () -> Unit,
    onRequestResetDemo: () -> Unit,
    onRequestClearAll: () -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
    onOpenOnlinePrivacy: () -> Unit,
) {
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_data_privacy_title), style = MaterialTheme.typography.labelMedium)
            Text(
                text =
                stringResource(
                    R.string.settings_tracked_summary,
                    state.subscriptions.size,
                    DistributionInfo.CHANNEL,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DataPrivacyActionButtons(
                onExportCsv = onExportCsv,
                onRequestClearCache = onRequestClearCache,
                onRequestResetDemo = onRequestResetDemo,
                onRequestClearAll = onRequestClearAll,
            )
            DataPrivacyLegalLinksRow(
                onOpenLegal = onOpenLegal,
                onOpenOnlinePrivacy = onOpenOnlinePrivacy,
            )
        }
    }
}

@Composable
private fun DataPrivacyActionButtons(
    onExportCsv: () -> Unit,
    onRequestClearCache: () -> Unit,
    onRequestResetDemo: () -> Unit,
    onRequestClearAll: () -> Unit,
) {
    val accents = LocalSubRadarAccents.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onExportCsv,
            modifier = Modifier.weight(1f).testTag("btn_settings_export_csv"),
        ) {
            Text(
                stringResource(R.string.action_export_csv),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onRequestClearCache,
            modifier = Modifier.weight(1f).testTag("btn_settings_clear_cache"),
        ) {
            Text(
                stringResource(R.string.settings_clear_cache),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onRequestResetDemo,
            modifier = Modifier.weight(1f).testTag("btn_settings_reset_demo"),
        ) {
            Text(
                stringResource(R.string.settings_reset_demo),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(
            onClick = onRequestClearAll,
            modifier = Modifier.weight(1f).testTag("btn_clear_all_subscriptions"),
        ) {
            Text(
                text = stringResource(R.string.settings_clear_all_subs),
                color = accents.vermilion,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DataPrivacyLegalLinksRow(onOpenLegal: (LegalDocType) -> Unit, onOpenOnlinePrivacy: () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextButton(
            onClick = { onOpenLegal(LegalDocType.PRIVACY) },
            modifier = Modifier.testTag("btn_settings_privacy_local"),
        ) {
            Text(stringResource(R.string.legal_privacy_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TextButton(
            onClick = onOpenOnlinePrivacy,
            modifier = Modifier.testTag("btn_settings_privacy_web"),
        ) {
            Text(
                stringResource(R.string.legal_privacy_web_link),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(
            onClick = { onOpenLegal(LegalDocType.TERMS) },
            modifier = Modifier.testTag("btn_settings_terms_local"),
        ) {
            Text(stringResource(R.string.legal_terms_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AboutAndGrowthCard(
    onRate: () -> Unit,
    onShare: () -> Unit,
    onFeedback: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_about_title), style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!DistributionInfo.IS_FOSS) {
                    OutlinedButton(onClick = onRate, modifier = Modifier.weight(1f).testTag("btn_rate_app")) {
                        Text(
                            stringResource(R.string.settings_rate_app),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f).testTag("btn_share_app")) {
                    Text(
                        stringResource(R.string.settings_share_app),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onFeedback, modifier = Modifier.testTag("btn_send_feedback")) {
                    Text(
                        stringResource(R.string.settings_send_feedback),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(onClick = onOpenLicenses, modifier = Modifier.testTag("btn_open_licenses")) {
                    Text(stringResource(R.string.legal_licenses_title), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            val versionLine =
                stringResource(
                    R.string.settings_version_line,
                    BuildConfig.VERSION_NAME,
                    BuildConfig.VERSION_CODE,
                    DistributionInfo.CHANNEL,
                )
            Text(
                text = versionLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DeveloperPreviewSection(
    appTier: AppTier,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onToggleTier: (Boolean) -> Unit,
) {
    if (!BuildConfig.DEBUG && BuildConfig.FLAVOR != "foss") return
    val accents = LocalSubRadarAccents.current
    val isPro = appTier == AppTier.PRO
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(onClick = onToggleExpanded)
                    .testTag("developer_preview_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.settings_dev_preview_title), style = MaterialTheme.typography.labelMedium)
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription =
                    if (expanded) {
                        stringResource(R.string.cd_collapse_preview)
                    } else {
                        stringResource(R.string.cd_expand_preview)
                    },
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.settings_pro_feature_preview),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            MetricPill(
                                text =
                                if (isPro) {
                                    stringResource(R.string.settings_pro_preview_unlocked)
                                } else {
                                    stringResource(R.string.settings_free_tier_active)
                                },
                                container =
                                if (isPro) accents.mintContainer else MaterialTheme.colorScheme.primaryContainer,
                                content =
                                if (isPro) accents.onMintContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Switch(
                            checked = isPro,
                            onCheckedChange = onToggleTier,
                            modifier = Modifier.testTag("pro_preview_switch"),
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_dev_preview_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun computeInitials(displayName: String, email: String): String {
    val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
        parts.size == 1 -> parts[0].take(2).uppercase()
        email.isNotBlank() -> email.take(2).uppercase()
        else -> "SR"
    }
}

@Suppress("LongParameterList")
private fun launchSubscriptionsCsvExport(
    context: Context,
    state: SubRadarUiState,
    scope: CoroutineScope,
    shareTitle: String,
    exportErrorMsg: String,
    onError: (String) -> Unit,
) {
    scope.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                val csv =
                    BackupReportFormatter.subscriptionsToCsv(
                        state.subscriptions,
                        state.preferences.baseCurrencyCode,
                        state.fxRates,
                    )
                ExportManager.writeTextExport(context, "subradar-subscriptions.csv", csv)
            }
        }.onSuccess { file ->
            ExportManager.shareFile(context, file, "text/csv", shareTitle)
        }.onFailure {
            onError(exportErrorMsg)
        }
    }
}

private fun openPlayListing(context: Context) {
    if (DistributionInfo.IS_FOSS) return
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${BuildConfig.APPLICATION_ID}"))
    val webIntent =
        Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"),
        )
    runCatching { context.startActivity(marketIntent) }.onFailure { runCatching { context.startActivity(webIntent) } }
}

private fun shareSubRadarApp(context: Context) {
    val storeUrl =
        if (DistributionInfo.IS_FOSS) {
            "https://github.com/maansinghsidhu/northfield-software-ltd"
        } else {
            "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
        }
    val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                context.getString(R.string.share_app_text, storeUrl),
            )
        }
    runCatching {
        context.startActivity(
            Intent.createChooser(shareIntent, context.getString(R.string.share_app_chooser)),
        )
    }
}

private fun sendFeedbackEmail(context: Context) {
    val mailIntent =
        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:maanindersinghsidhu@gmail.com")).apply {
            putExtra(
                Intent.EXTRA_SUBJECT,
                context.getString(
                    R.string.feedback_email_subject,
                    BuildConfig.VERSION_NAME,
                    DistributionInfo.CHANNEL,
                ),
            )
        }
    runCatching { context.startActivity(mailIntent) }.onFailure { shareSubRadarApp(context) }
}
