package io.appfactory.subradar.ui.screens.radar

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
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.R
import io.appfactory.subradar.platform.AppTier
import io.appfactory.subradar.ui.components.BurnRateHeroCard
import io.appfactory.subradar.ui.components.SubscriptionLedgerCard
import io.appfactory.subradar.ui.components.SwissLedgerCard
import io.appfactory.subradar.ui.components.ThirtyDayCalendarStrip
import io.appfactory.subradar.ui.components.UrgentTrialAlertStrip
import io.appfactory.subradar.ui.state.RadarWindowFilter
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubRadarUiState

@Composable
fun RadarScreen(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit, modifier: Modifier = Modifier) {
    val displayedUpcoming = filterUpcoming(state)

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("radar_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "hero") {
            BurnRateHeroCard(
                summary = state.burnRate,
                rates = state.fxRates,
                showAnnual = state.showAnnualBurnInHero,
                onTogglePeriod = { onAction(SubRadarAction.ToggleBurnHeroPeriod) },
            )
        }

        val urgentTrials = state.burnRate.urgentTrials
        if (urgentTrials.isNotEmpty()) {
            item(key = "urgent_trials") {
                val first = urgentTrials.first()
                UrgentTrialAlertStrip(
                    trialCount = urgentTrials.size,
                    firstTrialName = first.subscription.name,
                    daysLeft = first.daysRemaining,
                    onOpenTrial = { onAction(SubRadarAction.OpenDetail(first.subscription.id)) },
                )
            }
        }

        item(key = "calendar_strip") {
            ThirtyDayCalendarStrip(
                buckets = state.burnRate.thirtyDayCalendar,
                selectedEpochDay = state.selectedCalendarEpochDay,
                onSelectDay = { epochDay -> onAction(SubRadarAction.SelectCalendarDay(epochDay)) },
            )
        }

        item(key = "filter_row") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RadarWindowFilter.entries, key = { it.name }) { filter ->
                    FilterChip(
                        selected = state.radarFilter == filter,
                        onClick = { onAction(SubRadarAction.SelectRadarFilter(filter)) },
                        label = { Text(stringResource(filter.labelRes)) },
                        modifier = Modifier.testTag("radar_filter_${filter.name}"),
                    )
                }
            }
        }

        if (displayedUpcoming.isEmpty()) {
            item(key = "empty_radar") {
                EmptyRadarCard(onAdd = { onAction(SubRadarAction.OpenEditor()) })
            }
        } else {
            items(
                items = displayedUpcoming,
                key = { "${it.subscription.id}_${it.dueEpochDay}" },
            ) { item ->
                val hikePct =
                    if (state.appTier == AppTier.PRO) {
                        state.priceHikeSummaries[item.subscription.id]?.cumulativeInflationPercent
                    } else {
                        null
                    }
                SubscriptionLedgerCard(
                    subscription = item.subscription,
                    baseCurrencyCode = state.preferences.baseCurrencyCode,
                    rates = state.fxRates,
                    hapticsEnabled = state.preferences.hapticsEnabled,
                    inflationPercentBadge = hikePct,
                    onOpenDetail = { onAction(SubRadarAction.OpenDetail(item.subscription.id)) },
                    onMarkPaid = { onAction(SubRadarAction.MarkPaid(item.subscription.id)) },
                    onSnooze = { onAction(SubRadarAction.SnoozeSubscription(item.subscription.id)) },
                )
            }
        }
    }
}

@Composable
private fun EmptyRadarCard(onAdd: () -> Unit) {
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.empty_radar_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.empty_radar_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAdd,
                    modifier = Modifier.testTag("btn_empty_radar_add"),
                ) {
                    Text(stringResource(R.string.action_add_subscription))
                }
            }
        }
    }
}

private fun filterUpcoming(state: SubRadarUiState) = state.burnRate.upcoming30Days.filter { item ->
    val matchesDay =
        state.selectedCalendarEpochDay == null || item.dueEpochDay == state.selectedCalendarEpochDay
    val matchesFilter =
        when (state.radarFilter) {
            RadarWindowFilter.ALL_UPCOMING -> true
            RadarWindowFilter.TRIALS_ONLY -> item.isFreeTrialExpiry
            RadarWindowFilter.SEVEN_DAYS -> item.daysRemaining in 0L..7L
        }
    matchesDay && matchesFilter
}
