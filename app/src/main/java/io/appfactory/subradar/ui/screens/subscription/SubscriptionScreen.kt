package io.appfactory.subradar.ui.screens.subscription

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.BuildConfig
import io.appfactory.subradar.R
import io.appfactory.subradar.platform.AppTier
import io.appfactory.subradar.platform.BillingPlanOption
import io.appfactory.subradar.platform.BillingProductOffer
import io.appfactory.subradar.platform.DistributionInfo
import io.appfactory.subradar.ui.components.MetricPill
import io.appfactory.subradar.ui.components.SwissLedgerCard
import io.appfactory.subradar.ui.screens.settings.LegalDocType
import io.appfactory.subradar.ui.screens.settings.LegalDocumentDialog
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubRadarUiState
import io.appfactory.subradar.ui.theme.LocalSubRadarAccents
import io.appfactory.subradar.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun SubscriptionScreen(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit, modifier: Modifier = Modifier) {
    BackHandler { onAction(SubRadarAction.OpenModalScreen(null)) }
    val context = LocalContext.current
    val selectedPlan = state.selectedBillingPlan
    var showPreviewUpgradeInfo by rememberSaveable { mutableStateOf(false) }
    var activeLegalDoc by rememberSaveable { mutableStateOf<LegalDocType?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true }.testTag("subscription_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.plans_screen_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { onAction(SubRadarAction.OpenModalScreen(null)) },
                        modifier = Modifier.testTag("btn_plans_back"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { innerPadding ->
        SubscriptionBodyContent(
            state = state,
            selectedPlan = selectedPlan,
            onSelectPlan = { onAction(SubRadarAction.SelectBillingPlan(it)) },
            onUpgrade = {
                if (state.isBillingLive) {
                    onAction(SubRadarAction.PurchasePlan(selectedPlan, context.findActivity()))
                } else {
                    showPreviewUpgradeInfo = true
                }
            },
            onRestore = { onAction(SubRadarAction.RestorePurchases) },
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
            planTitle = stringResource(selectedPlan.titleRes),
            onDismiss = { showPreviewUpgradeInfo = false },
            onTryPreview = {
                onAction(SubRadarAction.SetPreviewTier(AppTier.PRO))
                showPreviewUpgradeInfo = false
            },
        )
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(
            docType = doc,
            onDismiss = { activeLegalDoc = null },
            onOpenExternalError = { msg -> onAction(SubRadarAction.ShowStatus(msg)) },
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Suppress("LongParameterList")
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
    val selectedOffer = state.billingCatalog.offers[selectedPlan]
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
        PricingOptionsCard(
            selectedPlan = selectedPlan,
            offers = state.billingCatalog.offers,
            onSelectPlan = onSelectPlan,
        )
        PlanActionsSection(
            isPro = state.appTier == AppTier.PRO,
            isBillingLive = state.isBillingLive,
            hasPendingPurchase = state.billingCatalog.hasPendingPurchase,
            selectedPlan = selectedPlan,
            selectedOffer = selectedOffer,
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
                Text(stringResource(R.string.plans_current_label), style = MaterialTheme.typography.labelMedium)
                MetricPill(
                    text =
                    if (isPro) {
                        stringResource(R.string.plans_badge_pro_active)
                    } else {
                        stringResource(R.string.plans_badge_free_plan)
                    },
                    container = if (isPro) accents.mintContainer else MaterialTheme.colorScheme.primaryContainer,
                    content = if (isPro) accents.onMintContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(
                text =
                if (isPro) {
                    stringResource(R.string.plans_desc_pro)
                } else {
                    stringResource(R.string.plans_desc_free)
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
            Text(stringResource(R.string.plans_comparison_title), style = MaterialTheme.typography.labelMedium)
            ComparisonGroup(
                title = stringResource(R.string.plans_free_group_title),
                items =
                listOf(
                    stringResource(R.string.plans_free_feat_1),
                    stringResource(R.string.plans_free_feat_2),
                    stringResource(R.string.plans_free_feat_3),
                    stringResource(R.string.plans_free_feat_4),
                    stringResource(R.string.plans_free_feat_5),
                ),
                accentColor = MaterialTheme.colorScheme.primary,
            )
            HorizontalDivider()
            ComparisonGroup(
                title = stringResource(R.string.plans_pro_group_title),
                items =
                listOf(
                    stringResource(R.string.plans_pro_feat_1),
                    stringResource(R.string.plans_pro_feat_2),
                    stringResource(R.string.plans_pro_feat_3),
                    stringResource(R.string.plans_pro_feat_4),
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
private fun PricingOptionsCard(
    selectedPlan: BillingPlanOption,
    offers: Map<BillingPlanOption, BillingProductOffer>,
    onSelectPlan: (BillingPlanOption) -> Unit,
) {
    val accents = LocalSubRadarAccents.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.plans_choose_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BillingPlanOption.entries.forEach { plan ->
            val selected = plan == selectedPlan
            val offer = offers[plan]
            val priceText = offer?.formattedPrice ?: stringResource(plan.priceRes)
            val subtitleText =
                if (offer?.hasIntroOffer == true) {
                    stringResource(
                        R.string.plan_intro_then_cycle,
                        offer.introFormattedPrice.orEmpty(),
                        formatOfferCyclePrice(plan, offer.formattedPrice),
                    )
                } else {
                    stringResource(plan.subtitleRes)
                }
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
                            Text(stringResource(plan.titleRes), style = MaterialTheme.typography.titleSmall)
                            plan.badgeRes?.let { badgeRes ->
                                MetricPill(
                                    text = stringResource(badgeRes),
                                    container = accents.mintContainer,
                                    content = accents.onMintContainer,
                                )
                            }
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = priceText,
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun PlanActionsSection(
    isPro: Boolean,
    isBillingLive: Boolean,
    hasPendingPurchase: Boolean,
    selectedPlan: BillingPlanOption,
    selectedOffer: BillingProductOffer?,
    onUpgrade: () -> Unit,
    onRestore: () -> Unit,
    onManagePlaySub: () -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
) {
    val planTitle = stringResource(selectedPlan.titleRes)
    val ctaLabel =
        when {
            isPro -> stringResource(R.string.plans_cta_active, planTitle)
            isBillingLive && selectedOffer?.hasIntroOffer == true ->
                stringResource(R.string.cta_start_intro_7d, selectedOffer.introFormattedPrice.orEmpty())
            else -> stringResource(R.string.plans_cta_continue, planTitle)
        }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isBillingLive || BuildConfig.DEBUG) {
            Button(
                onClick = onUpgrade,
                modifier = Modifier.fillMaxWidth().testTag("btn_upgrade_plan"),
            ) {
                Text(
                    text = ctaLabel,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        PlanDisclosureNotice(
            isPro = isPro,
            isBillingLive = isBillingLive,
            hasPendingPurchase = hasPendingPurchase,
            selectedPlan = selectedPlan,
            selectedOffer = selectedOffer,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onRestore,
                modifier = Modifier.weight(1f).testTag("btn_restore_purchases"),
            ) {
                Text(
                    stringResource(R.string.plans_restore_purchases),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!DistributionInfo.IS_FOSS) {
                OutlinedButton(
                    onClick = onManagePlaySub,
                    modifier = Modifier.weight(1f).testTag("btn_play_manage_sub"),
                ) {
                    Text(
                        stringResource(R.string.plans_manage_on_play),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton(
                onClick = { onOpenLegal(LegalDocType.TERMS) },
                modifier = Modifier.testTag("btn_plans_terms"),
            ) {
                Text(stringResource(R.string.legal_terms_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(
                onClick = { onOpenLegal(LegalDocType.PRIVACY) },
                modifier = Modifier.testTag("btn_plans_privacy"),
            ) {
                Text(stringResource(R.string.legal_privacy_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun PlanDisclosureNotice(
    isPro: Boolean,
    isBillingLive: Boolean,
    hasPendingPurchase: Boolean,
    selectedPlan: BillingPlanOption,
    selectedOffer: BillingProductOffer?,
) {
    if (hasPendingPurchase) {
        Text(
            text = stringResource(R.string.sub_pending_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    } else if (isBillingLive && !isPro && selectedOffer?.hasIntroOffer == true) {
        Text(
            text =
            stringResource(
                R.string.sub_disclosure_renewal,
                selectedOffer.introFormattedPrice.orEmpty(),
                formatOfferCyclePrice(selectedPlan, selectedOffer.formattedPrice),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    } else if (isBillingLive && !isPro && selectedPlan.isSubscription) {
        val displayPrice =
            selectedOffer?.formattedPrice?.let { formatOfferCyclePrice(selectedPlan, it) }
                ?: stringResource(selectedPlan.priceRes)
        Text(
            text = stringResource(R.string.sub_disclosure_renewal_standard, displayPrice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun formatOfferCyclePrice(plan: BillingPlanOption, formattedPrice: String): String = when (plan) {
    BillingPlanOption.MONTHLY -> "$formattedPrice/mo"
    BillingPlanOption.YEARLY -> "$formattedPrice/yr"
    BillingPlanOption.LIFETIME -> formattedPrice
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun UpgradeComingSoonDialog(planTitle: String, onDismiss: () -> Unit, onTryPreview: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_upgrade_coming_soon"),
        title = { Text(stringResource(R.string.plans_coming_soon_title, planTitle)) },
        text = {
            Text(
                text = stringResource(R.string.plans_coming_soon_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            if (BuildConfig.DEBUG) {
                Button(
                    onClick = onTryPreview,
                    modifier = Modifier.testTag("btn_preview_pro_now"),
                ) {
                    Text(stringResource(R.string.plans_preview_pro_now))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_close_upgrade_dialog"),
            ) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}
