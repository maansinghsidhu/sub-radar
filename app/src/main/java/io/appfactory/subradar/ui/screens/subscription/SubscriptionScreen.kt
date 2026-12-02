package io.appfactory.subradar.ui.screens.subscription

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.platform.AppTier
import io.appfactory.subradar.ui.components.MetricPill
import io.appfactory.subradar.ui.components.SwissLedgerCard
import io.appfactory.subradar.ui.screens.settings.LegalDocType
import io.appfactory.subradar.ui.screens.settings.LegalDocumentDialog
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubRadarUiState
import io.appfactory.subradar.ui.theme.LocalSubRadarAccents
import io.appfactory.subradar.ui.theme.tabular

private enum class BillingPlanOption(
    val title: String,
    val price: String,
    val subtitle: String,
    val badge: String?,
) {
    MONTHLY("Monthly Pro", "$2.99 / month", "Flexible monthly access, cancel anytime", null),
    YEARLY("Annual Pro", "$19.99 / year", "Equivalent to $1.67 / month", "SAVE 44%"),
    LIFETIME("Lifetime Vault", "$39.99 once", "Pay once, keep Pro tools forever", "ONE-TIME"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun SubscriptionScreen(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit, modifier: Modifier = Modifier) {
    BackHandler { onAction(SubRadarAction.OpenModalScreen(null)) }
    val context = LocalContext.current
    var selectedPlan by rememberSaveable { mutableStateOf(BillingPlanOption.YEARLY) }
    var showPreviewUpgradeInfo by rememberSaveable { mutableStateOf(false) }
    var activeLegalDoc by rememberSaveable { mutableStateOf<LegalDocType?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true }.testTag("subscription_screen"),
        topBar = {
            TopAppBar(
                title = { Text("SubRadar Plans", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = { onAction(SubRadarAction.OpenModalScreen(null)) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { innerPadding ->
        SubscriptionBodyContent(
            state = state,
            selectedPlan = selectedPlan,
            onSelectPlan = { selectedPlan = it },
            onUpgrade = {
                if (state.isBillingLive) {
                    onAction(SubRadarAction.RefreshEntitlements)
                } else {
                    showPreviewUpgradeInfo = true
                }
            },
            onRestore = { onAction(SubRadarAction.RefreshEntitlements) },
            onManagePlaySub = {
                val intent =
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/account/subscriptions"),
                    )
                runCatching { context.startActivity(intent) }
            },
            onOpenLegal = { activeLegalDoc = it },
            modifier = Modifier.padding(innerPadding),
        )
    }

    if (showPreviewUpgradeInfo) {
        UpgradeComingSoonDialog(
            planTitle = selectedPlan.title,
            onDismiss = { showPreviewUpgradeInfo = false },
            onTryPreview = {
                onAction(SubRadarAction.SetPreviewTier(AppTier.PRO))
                showPreviewUpgradeInfo = false
            },
        )
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(docType = doc, onDismiss = { activeLegalDoc = null })
    }
}

@Composable
private fun SubscriptionBodyContent(
    state: SubRadarUiState,
    selectedPlan: BillingPlanOption,
    onSelectPlan: (BillingPlanOption) -> Unit,
    onUpgrade: () -> Unit,
    onRestore: () -> Unit,
    onManagePlaySub: () -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CurrentPlanStatusCard(appTier = state.appTier)
        FeatureComparisonCard()
        PricingOptionsCard(selectedPlan = selectedPlan, onSelectPlan = onSelectPlan)
        PlanActionsSection(
            isPro = state.appTier == AppTier.PRO,
            selectedPlan = selectedPlan,
            onUpgrade = onUpgrade,
            onRestore = onRestore,
            onManagePlaySub = onManagePlaySub,
            onOpenLegal = onOpenLegal,
        )
    }
}

@Composable
private fun CurrentPlanStatusCard(appTier: AppTier) {
    val accents = LocalSubRadarAccents.current
    val isPro = appTier == AppTier.PRO
    SwissLedgerCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (isPro) accents.mint else MaterialTheme.colorScheme.primary,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("CURRENT PLAN", style = MaterialTheme.typography.labelMedium)
                MetricPill(
                    text = if (isPro) "PRO ACTIVE" else "FREE PLAN",
                    container = if (isPro) accents.mintContainer else MaterialTheme.colorScheme.primaryContainer,
                    content = if (isPro) accents.onMintContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(
                text =
                if (isPro) {
                    "You have full access to the What-If Savings Simulator, Price-Hike Inflation Tracker, " +
                        "Household Seat Splitter, and AES-256-GCM Encrypted Vault."
                } else {
                    "Your core subscription radar, trial alerts, 30-day calendar, and FX normalizer are free forever."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FeatureComparisonCard() {
    val accents = LocalSubRadarAccents.current
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("FREE VS PRO COMPARISON", style = MaterialTheme.typography.labelMedium)
            ComparisonGroup(
                title = "Free Forever (Offline Core)",
                items =
                listOf(
                    "Unlimited subscriptions, bills & free trials",
                    "Monthly & annual burn-rate KPIs + category strip",
                    "Kinetic 30-day renewal calendar & swipe-to-pay",
                    "Multi-currency FX normalizer + CSV export",
                    "Glance Home Widget, App Shortcuts & alert actions",
                ),
                accentColor = MaterialTheme.colorScheme.primary,
            )
            HorizontalDivider()
            ComparisonGroup(
                title = "SubRadar Pro Intelligence Lab",
                items =
                listOf(
                    "What-If Annual Billing & Cancellation Simulator",
                    "Price-Hike History & Cumulative Inflation % Tracker",
                    "Household & Shared-Plan Seat Splitter",
                    "AES-256-GCM Encrypted Vault + Annual PDF Reports",
                ),
                accentColor = accents.mint,
            )
        }
    }
}

@Composable
private fun ComparisonGroup(title: String, items: List<String>, accentColor: androidx.compose.ui.graphics.Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = accentColor)
        items.forEach { feature ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.padding(top = 2.dp).size(16.dp),
                )
                Text(feature, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun PricingOptionsCard(selectedPlan: BillingPlanOption, onSelectPlan: (BillingPlanOption) -> Unit) {
    val accents = LocalSubRadarAccents.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "CHOOSE YOUR PLAN",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BillingPlanOption.entries.forEach { plan ->
            val selected = plan == selectedPlan
            SwissLedgerCard(
                modifier = Modifier.fillMaxWidth().testTag("plan_option_${plan.name}"),
                borderColor = if (selected) MaterialTheme.colorScheme.primary else accents.hairline,
                onClick = { onSelectPlan(plan) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector =
                        if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(plan.title, style = MaterialTheme.typography.titleSmall)
                            plan.badge?.let { badge ->
                                MetricPill(
                                    text = badge,
                                    container = accents.mintContainer,
                                    content = accents.onMintContainer,
                                )
                            }
                        }
                        Text(
                            text = plan.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = plan.price,
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanActionsSection(
    isPro: Boolean,
    selectedPlan: BillingPlanOption,
    onUpgrade: () -> Unit,
    onRestore: () -> Unit,
    onManagePlaySub: () -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onUpgrade,
            modifier = Modifier.fillMaxWidth().testTag("btn_upgrade_plan"),
        ) {
            Text(
                text = if (isPro) "Pro Active · ${selectedPlan.title}" else "Continue with ${selectedPlan.title}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onRestore,
                modifier = Modifier.weight(1f).testTag("btn_restore_purchases"),
            ) {
                Text("Restore Purchases", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onManagePlaySub,
                modifier = Modifier.weight(1f).testTag("btn_play_manage_sub"),
            ) {
                Text("Manage on Play", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = { onOpenLegal(LegalDocType.TERMS) }) {
                Text("Terms of Service", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = { onOpenLegal(LegalDocType.PRIVACY) }) {
                Text("Privacy Policy", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun UpgradeComingSoonDialog(planTitle: String, onDismiss: () -> Unit, onTryPreview: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("SubRadar Pro ($planTitle)") },
        text = {
            Text(
                text =
                "Google Play purchases will be activated on store launch. " +
                    "You can explore every Pro Intelligence Lab feature right now using Pro Preview.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onTryPreview) {
                Text("Preview Pro Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}
