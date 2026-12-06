package io.appfactory.subradar.ui.screens.bills

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.R
import io.appfactory.subradar.data.seed.StarterCatalogData
import io.appfactory.subradar.domain.model.SubscriptionCategory
import io.appfactory.subradar.domain.model.SubscriptionStatus
import io.appfactory.subradar.platform.AppTier
import io.appfactory.subradar.ui.components.SubscriptionLedgerCard
import io.appfactory.subradar.ui.components.SwissLedgerCard
import io.appfactory.subradar.ui.state.BillsStatusFilter
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubRadarUiState

@Composable
fun BillsScreen(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit, modifier: Modifier = Modifier) {
    val localizedCategoryNames =
        SubscriptionCategory.entries.associateWith { stringResource(it.labelRes) }
    val filtered = filterBills(state, localizedCategoryNames)

    LazyColumn(
        modifier = modifier.fillMaxSize().imePadding().testTag("bills_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "search") {
            OutlinedTextField(
                value = state.billsSearchQuery,
                onValueChange = { onAction(SubRadarAction.UpdateBillsSearch(it)) },
                modifier = Modifier.fillMaxWidth().testTag("bills_search_input"),
                label = { Text(stringResource(R.string.bills_search_label)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
            )
        }

        item(key = "status_filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(BillsStatusFilter.entries, key = { it.name }) { filter ->
                    FilterChip(
                        selected = state.billsStatusFilter == filter,
                        onClick = { onAction(SubRadarAction.SelectBillsStatusFilter(filter)) },
                        label = { Text(stringResource(filter.labelRes)) },
                        modifier = Modifier.testTag("bills_status_${filter.name}"),
                    )
                }
            }
        }

        item(key = "category_filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SubscriptionCategory.entries, key = { it.name }) { category ->
                    FilterChip(
                        selected = state.billsCategoryFilter == category,
                        onClick = { onAction(SubRadarAction.SelectBillsCategoryFilter(category)) },
                        label = { Text(stringResource(category.shortLabelRes)) },
                        modifier = Modifier.testTag("bills_cat_${category.name}"),
                    )
                }
            }
        }

        item(key = "quick_templates") {
            QuickPickTemplateBar(onAction = onAction)
        }

        if (filtered.isEmpty()) {
            item(key = "bills_empty") {
                EmptyBillsCard(onAdd = { onAction(SubRadarAction.OpenEditor()) })
            }
        } else {
            items(filtered, key = { it.id }) { sub ->
                val hikePct =
                    if (state.appTier == AppTier.PRO) {
                        state.priceHikeSummaries[sub.id]?.cumulativeInflationPercent
                    } else {
                        null
                    }
                SubscriptionLedgerCard(
                    subscription = sub,
                    baseCurrencyCode = state.preferences.baseCurrencyCode,
                    rates = state.fxRates,
                    hapticsEnabled = state.preferences.hapticsEnabled,
                    inflationPercentBadge = hikePct,
                    onOpenDetail = { onAction(SubRadarAction.OpenDetail(sub.id)) },
                    onMarkPaid = { onAction(SubRadarAction.MarkPaid(sub.id)) },
                    onSnooze = { onAction(SubRadarAction.SnoozeSubscription(sub.id)) },
                )
            }
        }
    }
}

@Composable
private fun QuickPickTemplateBar(onAction: (SubRadarAction) -> Unit) {
    Column {
        Text(
            text = stringResource(R.string.bills_quick_pick_title),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StarterCatalogData.quickPickTemplates.take(8), key = { it.id }) { tpl ->
                AssistChip(
                    onClick = {
                        onAction(SubRadarAction.OpenEditor())
                        onAction(SubRadarAction.ApplyTemplateToDraft(tpl))
                    },
                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    label = { Text(tpl.name) },
                    modifier = Modifier.testTag("bills_quick_pick_${tpl.id}"),
                )
            }
        }
    }
}

@Composable
private fun EmptyBillsCard(onAdd: () -> Unit) {
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(stringResource(R.string.empty_bills_title), style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.empty_bills_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAdd,
                    modifier = Modifier.testTag("btn_empty_bills_add"),
                ) {
                    Text(stringResource(R.string.action_add_subscription))
                }
            }
        }
    }
}

private fun filterBills(state: SubRadarUiState, localizedCategoryNames: Map<SubscriptionCategory, String>) =
    state.subscriptions.filter { sub ->
        val query = state.billsSearchQuery.trim()
        val localizedCat = localizedCategoryNames[sub.category].orEmpty()
        val matchesQuery =
            query.isEmpty() ||
                sub.name.contains(query, ignoreCase = true) ||
                sub.notes.contains(query, ignoreCase = true) ||
                sub.category.label.contains(query, ignoreCase = true) ||
                localizedCat.contains(query, ignoreCase = true)
        val matchesStatus =
            when (state.billsStatusFilter) {
                BillsStatusFilter.ALL -> true
                BillsStatusFilter.ACTIVE -> sub.status == SubscriptionStatus.ACTIVE
                BillsStatusFilter.FREE_TRIAL -> sub.status == SubscriptionStatus.FREE_TRIAL
                BillsStatusFilter.PAUSED -> sub.status == SubscriptionStatus.PAUSED
                BillsStatusFilter.CANCELLED -> sub.status == SubscriptionStatus.CANCELLED
            }
        val matchesCategory = state.billsCategoryFilter == null || sub.category == state.billsCategoryFilter
        matchesQuery && matchesStatus && matchesCategory
    }
