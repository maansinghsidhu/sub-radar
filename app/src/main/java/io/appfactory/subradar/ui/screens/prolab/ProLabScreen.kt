package io.appfactory.subradar.ui.screens.prolab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.platform.AppTier
import io.appfactory.subradar.ui.components.MetricPill
import io.appfactory.subradar.ui.components.SwissLedgerCard
import io.appfactory.subradar.ui.state.ProLabTab
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubRadarModalScreen
import io.appfactory.subradar.ui.state.SubRadarUiState
import io.appfactory.subradar.ui.theme.LocalSubRadarAccents
import io.appfactory.subradar.ui.theme.tabular

@Composable
fun ProLabScreen(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit, modifier: Modifier = Modifier) {
    val isPro = state.appTier == AppTier.PRO

    Column(
        modifier = modifier.fillMaxSize().testTag("pro_lab_screen"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ProTierStatusBanner(
                isPro = isPro,
                onAction = onAction,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProLabTab.entries, key = { it.name }) { tab ->
                    FilterChip(
                        selected = state.activeProTab == tab,
                        onClick = { onAction(SubRadarAction.SelectProTab(tab)) },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag(tab.testTag),
                    )
                }
            }
        }

        val listState = rememberLazyListState()
        LaunchedEffect(state.activeProTab) {
            listState.scrollToItem(0)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!isPro) {
                item(key = "locked_preview") {
                    LockedProTeaserCard(
                        state = state,
                        onOpenPlans = {
                            onAction(SubRadarAction.OpenModalScreen(SubRadarModalScreen.SUBSCRIPTION_PLANS))
                        },
                    )
                }
            } else {
                item(key = "active_pro_tool") {
                    when (state.activeProTab) {
                        ProLabTab.SAVINGS -> SavingsSimulatorSection(state = state, onAction = onAction)
                        ProLabTab.INFLATION -> PriceHikeLeaderboardSection(state = state, onAction = onAction)
                        ProLabTab.SEATS -> SeatSplitterSection(state = state, onAction = onAction)
                        ProLabTab.VAULT -> ReportsAndVaultSection(state = state, onAction = onAction)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProTierStatusBanner(isPro: Boolean, onAction: (SubRadarAction) -> Unit) {
    val accents = LocalSubRadarAccents.current
    SwissLedgerCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (isPro) accents.mint else MaterialTheme.colorScheme.primary,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                MetricPill(
                    text = if (isPro) "PRO PLAN ACTIVE" else "FREE PLAN · PRO AVAILABLE",
                    container = if (isPro) accents.mintContainer else MaterialTheme.colorScheme.primaryContainer,
                    content = if (isPro) accents.onMintContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text =
                    if (isPro) {
                        "What-If Simulator, Inflation Tracker, Seat Splitter & AES-256 Vault unlocked."
                    } else {
                        "Unlock What-If Simulator, Inflation Tracker, Seat Splitter & Encrypted Vault."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!isPro) {
                Button(
                    onClick = { onAction(SubRadarAction.OpenModalScreen(SubRadarModalScreen.SUBSCRIPTION_PLANS)) },
                    modifier = Modifier.testTag("btn_unlock_pro_preview"),
                ) {
                    Text("View Pro")
                }
            } else {
                TextButton(
                    onClick = { onAction(SubRadarAction.OpenModalScreen(SubRadarModalScreen.SUBSCRIPTION_PLANS)) },
                    modifier = Modifier.testTag("btn_revert_free"),
                ) {
                    Text("Manage Plan")
                }
            }
        }
    }
}

@Composable
private fun LockedProTeaserCard(state: SubRadarUiState, onOpenPlans: () -> Unit) {
    val totalSwitchSavings =
        state.simulationResult.switchCandidates.sumOf { it.annualSavingsBase }
    val formattedSavings =
        CurrencyNormalizer.formatMoney(
            amount = totalSwitchSavings,
            currencyCode = state.preferences.baseCurrencyCode,
            rates = state.fxRates,
        )
    val hikedServices =
        state.priceHikeSummaries.values.count { it.cumulativeInflationPercent > 0.0 }

    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "SubRadar Pro Intelligence Lab",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text =
                "Estimated annual savings from switching eligible plans: $formattedSavings/yr. " +
                    "$hikedServices services show recorded price hikes.",
                style = MaterialTheme.typography.bodyMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text =
                "Included in SubRadar Pro:\n" +
                    "• What-If Annual Billing & Cancellation Simulator\n" +
                    "• Cumulative Price-Hike Inflation Tracker\n" +
                    "• Household & Shared-Plan Seat Splitter\n" +
                    "• AES-256-GCM Encrypted Vault + Annual PDF/CSV Reports",
                style = MaterialTheme.typography.bodySmall,
            )
            Button(
                onClick = onOpenPlans,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Explore Pro Plans")
            }
        }
    }
}
