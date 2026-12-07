package io.appfactory.subradar.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.R
import io.appfactory.subradar.data.seed.StarterCatalogData
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.model.BillingCycle
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.SubscriptionCategory
import io.appfactory.subradar.domain.model.SubscriptionStatus
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubscriptionEditorDraft

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun AddEditSubscriptionSheet(
    draft: SubscriptionEditorDraft,
    fxRates: Map<String, FxRateEntry>,
    errorMessage: String?,
    onAction: (SubRadarAction) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val displayError = draft.validationError ?: errorMessage
    ModalBottomSheet(
        onDismissRequest = { onAction(SubRadarAction.CloseEditor) },
        sheetState = sheetState,
        modifier =
        Modifier
            .semantics { testTagsAsResourceId = true }
            .testTag("add_subscription_sheet"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().imePadding().navigationBarsPadding(),
        ) {
            Column(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text =
                    if (draft.editingId == null) {
                        stringResource(R.string.sheet_add_sub_title)
                    } else {
                        stringResource(R.string.sheet_edit_sub_title)
                    },
                    style = MaterialTheme.typography.headlineMedium,
                )

                if (draft.editingId == null) {
                    QuickPickTemplateStrip(onSelect = { onAction(SubRadarAction.ApplyTemplateToDraft(it)) })
                }

                CoreFieldsSection(
                    draft = draft,
                    fxRates = fxRates,
                    onUpdate = { onAction(SubRadarAction.UpdateDraft(it)) },
                )
                ScheduleAndTrialSection(draft = draft, onUpdate = { onAction(SubRadarAction.UpdateDraft(it)) })
                ExtraOptionsSection(draft = draft, onUpdate = { onAction(SubRadarAction.UpdateDraft(it)) })
            }

            if (!displayError.isNullOrBlank()) {
                Text(
                    text = displayError,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp).testTag("editor_validation_error"),
                )
            }

            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { onAction(SubRadarAction.CloseEditor) },
                    modifier = Modifier.weight(1f).testTag("btn_cancel_subscription"),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = { onAction(SubRadarAction.SaveDraft()) },
                    modifier = Modifier.weight(1f).testTag("btn_save_subscription"),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}

@Composable
private fun QuickPickTemplateStrip(onSelect: (io.appfactory.subradar.domain.model.ServiceTemplate) -> Unit) {
    Column {
        Text(
            text = stringResource(R.string.editor_quick_pick_presets),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StarterCatalogData.quickPickTemplates.take(12), key = { it.id }) { tpl ->
                AssistChip(
                    onClick = { onSelect(tpl) },
                    label = { Text(tpl.name) },
                    modifier = Modifier.testTag("editor_preset_${tpl.id}"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoreFieldsSection(
    draft: SubscriptionEditorDraft,
    fxRates: Map<String, FxRateEntry>,
    onUpdate: (SubscriptionEditorDraft) -> Unit,
) {
    OutlinedTextField(
        value = draft.name,
        onValueChange = { onUpdate(draft.copy(name = it)) },
        label = { Text(stringResource(R.string.editor_service_name)) },
        modifier = Modifier.fillMaxWidth().testTag("input_sub_name"),
        singleLine = true,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = draft.amountText,
            onValueChange = { onUpdate(draft.copy(amountText = it)) },
            label = { Text(stringResource(R.string.editor_amount_label, draft.currencyCode)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f).testTag("input_sub_amount"),
            singleLine = true,
        )
        OutlinedTextField(
            value = draft.annualDiscountAmountText,
            onValueChange = { onUpdate(draft.copy(annualDiscountAmountText = it)) },
            label = { Text(stringResource(R.string.editor_annual_price_opt)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f).testTag("input_sub_annual_amount"),
            singleLine = true,
        )
    }

    Text(
        text = stringResource(R.string.editor_currency_header),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(CurrencyNormalizer.prioritizedRates(fxRates), key = { it.currencyCode }) { entry ->
            val code = entry.currencyCode
            FilterChip(
                selected = draft.currencyCode == code,
                onClick = { onUpdate(draft.copy(currencyCode = code)) },
                label = { Text(code) },
                modifier = Modifier.testTag("editor_currency_$code"),
            )
        }
    }

    Text(
        text = stringResource(R.string.editor_category_header),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SubscriptionCategory.entries.forEach { cat ->
            FilterChip(
                selected = draft.category == cat,
                onClick = { onUpdate(draft.copy(category = cat)) },
                label = { Text(stringResource(cat.shortLabelRes)) },
                modifier = Modifier.testTag("editor_category_${cat.name}"),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleAndTrialSection(draft: SubscriptionEditorDraft, onUpdate: (SubscriptionEditorDraft) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.editor_free_trial_tracker), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(R.string.editor_free_trial_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = draft.isFreeTrial,
            onCheckedChange = { enabled ->
                val nextStatus =
                    when {
                        enabled -> SubscriptionStatus.FREE_TRIAL
                        draft.status == SubscriptionStatus.FREE_TRIAL -> SubscriptionStatus.ACTIVE
                        else -> draft.status
                    }
                onUpdate(draft.copy(isFreeTrial = enabled, status = nextStatus))
            },
            modifier = Modifier.testTag("switch_free_trial"),
        )
    }

    if (draft.isFreeTrial) {
        OutlinedTextField(
            value = draft.trialDaysFromTodayText,
            onValueChange = { onUpdate(draft.copy(trialDaysFromTodayText = it)) },
            label = { Text(stringResource(R.string.editor_trial_days_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("input_trial_days"),
            singleLine = true,
        )
    } else {
        OutlinedTextField(
            value = draft.nextDueDaysFromTodayText,
            onValueChange = { onUpdate(draft.copy(nextDueDaysFromTodayText = it)) },
            label = { Text(stringResource(R.string.editor_next_renewal_days_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("input_next_renewal_days"),
            singleLine = true,
        )
    }

    Text(
        text = stringResource(R.string.editor_billing_cycle_header),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BillingCycle.entries.forEach { cycle ->
            FilterChip(
                selected = draft.billingCycle == cycle,
                onClick = { onUpdate(draft.copy(billingCycle = cycle)) },
                label = { Text(stringResource(cycle.labelRes)) },
                modifier = Modifier.testTag("editor_cycle_${cycle.name}"),
            )
        }
    }

    if (draft.billingCycle == BillingCycle.CUSTOM_DAYS) {
        OutlinedTextField(
            value = draft.customIntervalDaysText,
            onValueChange = { onUpdate(draft.copy(customIntervalDaysText = it)) },
            label = { Text(stringResource(R.string.editor_custom_interval_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("input_custom_interval_days"),
            singleLine = true,
        )
    }
}

@Composable
private fun ExtraOptionsSection(draft: SubscriptionEditorDraft, onUpdate: (SubscriptionEditorDraft) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.editor_alert_lead_time, draft.reminderDaysBefore),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(1, 3, 7).forEach { days ->
                FilterChip(
                    selected = draft.reminderDaysBefore == days,
                    onClick = { onUpdate(draft.copy(reminderDaysBefore = days)) },
                    label = { Text(stringResource(R.string.editor_days_chip, days)) },
                    modifier = Modifier.testTag("editor_reminder_${days}d"),
                )
            }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.editor_household_seats, draft.sharedSeats),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        val decreaseSeatsCd = stringResource(R.string.cd_decrease_seats)
        val increaseSeatsCd = stringResource(R.string.cd_increase_seats)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = { onUpdate(draft.copy(sharedSeats = (draft.sharedSeats - 1).coerceAtLeast(1))) },
                modifier = Modifier.testTag("btn_seats_minus").semantics { contentDescription = decreaseSeatsCd },
            ) {
                Text("-")
            }
            OutlinedButton(
                onClick = { onUpdate(draft.copy(sharedSeats = (draft.sharedSeats + 1).coerceAtMost(20))) },
                modifier = Modifier.testTag("btn_seats_plus").semantics { contentDescription = increaseSeatsCd },
            ) {
                Text("+")
            }
        }
    }
    ChecklistStepsEditor(draft = draft, onUpdate = onUpdate)
    OutlinedTextField(
        value = draft.notes,
        onValueChange = { onUpdate(draft.copy(notes = it)) },
        label = { Text(stringResource(R.string.editor_notes_label)) },
        modifier = Modifier.fillMaxWidth().testTag("input_sub_notes"),
    )
}

@Composable
private fun ChecklistStepsEditor(draft: SubscriptionEditorDraft, onUpdate: (SubscriptionEditorDraft) -> Unit) {
    var checklistItemInput by rememberSaveable { mutableStateOf("") }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = checklistItemInput,
            onValueChange = { checklistItemInput = it },
            label = { Text(stringResource(R.string.editor_checklist_step_label)) },
            modifier = Modifier.weight(1f).testTag("input_checklist_step"),
            singleLine = true,
        )
        OutlinedButton(
            onClick = {
                val trimmed = checklistItemInput.trim()
                if (trimmed.isNotEmpty()) {
                    onUpdate(draft.copy(cancellationChecklist = draft.cancellationChecklist + trimmed))
                    checklistItemInput = ""
                }
            },
            modifier = Modifier.testTag("btn_add_checklist_step"),
        ) {
            Text(stringResource(R.string.action_add))
        }
    }
    if (draft.cancellationChecklist.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            draft.cancellationChecklist.forEachIndexed { index, step ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${index + 1}. $step",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            val updated = draft.cancellationChecklist.filterIndexed { i, _ -> i != index }
                            onUpdate(draft.copy(cancellationChecklist = updated))
                        },
                        modifier = Modifier.testTag("btn_remove_checklist_step_$index"),
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_remove_checklist_step),
                        )
                    }
                }
            }
        }
    }
}
