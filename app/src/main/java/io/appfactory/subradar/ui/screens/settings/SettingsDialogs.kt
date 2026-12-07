package io.appfactory.subradar.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.R
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.platform.AccountState
import io.appfactory.subradar.platform.AppLocaleManager
import io.appfactory.subradar.platform.AuthProvider
import io.appfactory.subradar.ui.state.PendingReauthChallenge
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubRadarUiState

internal const val PRIVACY_POLICY_HUB_URL =
    "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#sub-radar"
internal const val DELETE_ACCOUNT_HUB_URL =
    "https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#sub-radar"

internal fun openExternalUrl(context: Context, url: String, onFallbackStatus: (String) -> Unit) {
    val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    runCatching { context.startActivity(intent) }.onFailure {
        onFallbackStatus(context.getString(R.string.msg_no_browser_for_url, url))
    }
}

internal enum class PendingDestructiveAction {
    CLEAR_SUBSCRIPTIONS,
    RESET_DEMO,
    CLEAR_CACHE,
}

enum class LegalDocType(val title: String, @StringRes val titleRes: Int, @StringRes val bodyRes: Int) {
    PRIVACY("Privacy Policy", R.string.legal_privacy_title, R.string.legal_privacy_body),
    TERMS("Terms of Service", R.string.legal_terms_title, R.string.legal_terms_body),
    LICENSES("Open-Source Licenses", R.string.legal_licenses_title, R.string.legal_licenses_body),
}

@Suppress("LongParameterList")
@Composable
internal fun SettingsDialogsHost(
    context: Context,
    state: SubRadarUiState,
    editingFxRate: FxRateEntry?,
    showLogoutConfirm: Boolean,
    deleteStep: Int,
    pendingDestructive: PendingDestructiveAction?,
    activeLegalDoc: LegalDocType?,
    showLanguageDialog: Boolean,
    onDismissFx: () -> Unit,
    onSaveFx: (String, Double) -> Unit,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onUpdateDeleteStep: (Int) -> Unit,
    onConfirmDeleteAccount: () -> Unit,
    onDismissDestructive: () -> Unit,
    onConfirmDestructive: (PendingDestructiveAction) -> Unit,
    onDismissLegal: () -> Unit,
    onDismissLanguage: () -> Unit,
    onAction: (SubRadarAction) -> Unit,
) {
    val activity = context as? Activity
    editingFxRate?.let { entry ->
        EditFxRateDialog(entry = entry, onDismiss = onDismissFx, onSave = { onSaveFx(entry.currencyCode, it) })
    }
    if (showLogoutConfirm) {
        LogoutConfirmDialog(onDismiss = onDismissLogout, onConfirm = onConfirmLogout)
    }
    val signedIn = state.accountState as? AccountState.SignedIn
    val onOpenExternalError: (String) -> Unit = { msg -> onAction(SubRadarAction.ShowStatus(msg)) }
    if (deleteStep == 1) {
        DeleteAccountStep1Dialog(
            email = signedIn?.email.orEmpty(),
            onDismiss = { onUpdateDeleteStep(0) },
            onContinue = { onUpdateDeleteStep(2) },
            onOpenExternalError = onOpenExternalError,
        )
    } else if (deleteStep == 2) {
        DeleteAccountStep2Dialog(
            isBusy = state.isAuthBusy,
            onDismiss = { onUpdateDeleteStep(0) },
            onConfirmDelete = onConfirmDeleteAccount,
        )
    }
    state.pendingReauthChallenge?.let { challenge ->
        ReauthenticateForDeleteDialog(
            challenge = challenge,
            isBusy = state.isAuthBusy,
            activity = activity,
            onDismiss = { onAction(SubRadarAction.DismissReauthChallenge) },
            onReauthGoogle = { activity?.let { onAction(SubRadarAction.ReauthenticateWithGoogleAndDelete(it)) } },
            onReauthEmail = { password -> onAction(SubRadarAction.ReauthenticateWithEmailAndDelete(password)) },
        )
    }
    pendingDestructive?.let { action ->
        DestructiveActionDialogRouter(action, onDismissDestructive, onConfirmDestructive)
    }
    activeLegalDoc?.let { doc ->
        LegalDocumentDialog(
            docType = doc,
            onDismiss = onDismissLegal,
            onOpenExternalError = onOpenExternalError,
        )
    }
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = onDismissLanguage)
    }
}

@Composable
private fun DestructiveActionDialogRouter(
    action: PendingDestructiveAction,
    onDismiss: () -> Unit,
    onConfirm: (PendingDestructiveAction) -> Unit,
) {
    val (title, body, label) =
        when (action) {
            PendingDestructiveAction.CLEAR_SUBSCRIPTIONS ->
                Triple(
                    stringResource(R.string.dialog_clear_subs_title),
                    stringResource(R.string.dialog_clear_subs_body),
                    stringResource(R.string.dialog_clear_subs_confirm),
                )
            PendingDestructiveAction.RESET_DEMO ->
                Triple(
                    stringResource(R.string.dialog_reset_demo_title),
                    stringResource(R.string.dialog_reset_demo_body),
                    stringResource(R.string.dialog_reset_demo_confirm),
                )
            PendingDestructiveAction.CLEAR_CACHE ->
                Triple(
                    stringResource(R.string.dialog_clear_cache_title),
                    stringResource(R.string.dialog_clear_cache_body),
                    stringResource(R.string.settings_clear_cache),
                )
        }
    ConfirmDestructiveActionDialog(
        title = title,
        body = body,
        confirmLabel = label,
        confirmTag = "btn_confirm_destructive",
        onDismiss = onDismiss,
        onConfirm = { onConfirm(action) },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LogoutConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_logout_confirm"),
        title = { Text(stringResource(R.string.dialog_logout_title)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_logout_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("btn_confirm_logout"),
            ) {
                Text(stringResource(R.string.settings_log_out))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_cancel_destructive"),
            ) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DeleteAccountStep1Dialog(
    email: String,
    onDismiss: () -> Unit,
    onContinue: () -> Unit,
    onOpenExternalError: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val accountLabel = email.ifBlank { stringResource(R.string.dialog_delete_current_user) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_delete_step1"),
        title = { Text(stringResource(R.string.dialog_delete_step1_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.dialog_delete_step1_body, accountLabel),
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(
                    onClick = { openExternalUrl(context, DELETE_ACCOUNT_HUB_URL, onOpenExternalError) },
                    modifier = Modifier.testTag("btn_online_delete_account"),
                ) {
                    Text(stringResource(R.string.dialog_delete_account_web_link))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("btn_delete_step1_continue"),
            ) {
                Text(stringResource(R.string.action_continue))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_cancel_destructive"),
            ) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DeleteAccountStep2Dialog(isBusy: Boolean, onDismiss: () -> Unit, onConfirmDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_delete_step2"),
        title = { Text(stringResource(R.string.dialog_delete_step2_title)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_delete_step2_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("btn_confirm_delete_account"),
            ) {
                Text(
                    if (isBusy) {
                        stringResource(R.string.dialog_delete_deleting)
                    } else {
                        stringResource(R.string.dialog_delete_permanently)
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(stringResource(R.string.dialog_keep_account))
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ReauthenticateForDeleteDialog(
    challenge: PendingReauthChallenge,
    isBusy: Boolean,
    activity: Activity?,
    onDismiss: () -> Unit,
    onReauthGoogle: () -> Unit,
    onReauthEmail: (String) -> Unit,
) {
    val context = LocalContext.current
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }
    val isGoogle = challenge.provider == AuthProvider.GOOGLE_FIREBASE

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_reauth_delete"),
        title = { Text(stringResource(R.string.dialog_reauth_title)) },
        text = {
            ReauthDialogBody(
                challenge = challenge,
                isGoogle = isGoogle,
                password = password,
                showPassword = showPassword,
                validationError = validationError,
                onPasswordChange = {
                    password = it
                    validationError = null
                },
                onTogglePassword = { showPassword = !showPassword },
            )
        },
        confirmButton = {
            Button(
                enabled = !isBusy && (!isGoogle || activity != null),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("btn_confirm_reauth_delete"),
                onClick = {
                    if (isGoogle) {
                        onReauthGoogle()
                    } else if (password.isBlank()) {
                        validationError = context.getString(R.string.dialog_reauth_enter_password)
                    } else {
                        onReauthEmail(password)
                    }
                },
            ) {
                Text(
                    when {
                        isBusy -> stringResource(R.string.dialog_reauth_verifying)
                        isGoogle -> stringResource(R.string.dialog_reauth_google)
                        else -> stringResource(R.string.dialog_reauth_verify_delete)
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun ReauthDialogBody(
    challenge: PendingReauthChallenge,
    isGoogle: Boolean,
    password: String,
    showPassword: Boolean,
    validationError: String?,
    onPasswordChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(challenge.message, style = MaterialTheme.typography.bodyMedium)
        if (!isGoogle) {
            if (challenge.email.isNotBlank()) {
                Text(
                    text = stringResource(R.string.dialog_reauth_account_line, challenge.email),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                label = { Text(stringResource(R.string.dialog_reauth_confirm_password)) },
                singleLine = true,
                visualTransformation =
                if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = onTogglePassword) {
                        Icon(
                            imageVector =
                            if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = stringResource(R.string.cd_toggle_password_visibility),
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth().testTag("input_reauth_password"),
            )
            if (!validationError.isNullOrBlank()) {
                Text(
                    text = validationError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ConfirmDestructiveActionDialog(
    title: String,
    body: String,
    confirmLabel: String,
    confirmTag: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_confirm_destructive"),
        title = { Text(title) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag(confirmTag),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_cancel_destructive"),
            ) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun EditFxRateDialog(entry: FxRateEntry, onDismiss: () -> Unit, onSave: (Double) -> Unit) {
    var rateText by rememberSaveable(entry.currencyCode) { mutableStateOf(entry.unitsPerUsd.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_edit_fx"),
        title = { Text(stringResource(R.string.dialog_fx_title, entry.currencyCode)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.dialog_fx_body, entry.displayName),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text(stringResource(R.string.dialog_fx_rate_label, entry.currencyCode)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_fx_rate"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = rateText.toDoubleOrNull()
                    if (parsed != null && parsed.isFinite() && parsed > 0.0) onSave(parsed)
                },
                modifier = Modifier.testTag("btn_save_fx_rate"),
            ) {
                Text(stringResource(R.string.dialog_fx_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_cancel_fx_rate"),
            ) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LegalDocumentDialog(docType: LegalDocType, onDismiss: () -> Unit, onOpenExternalError: (String) -> Unit = {}) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_legal_document"),
        title = { Text(stringResource(docType.titleRes)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(docType.bodyRes), style = MaterialTheme.typography.bodySmall)
                if (docType == LegalDocType.PRIVACY) {
                    TextButton(
                        onClick = { openExternalUrl(context, PRIVACY_POLICY_HUB_URL, onOpenExternalError) },
                        modifier = Modifier.testTag("btn_online_privacy_policy"),
                    ) {
                        Text(stringResource(R.string.legal_privacy_web_link))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("btn_legal_close"),
            ) { Text(stringResource(R.string.action_close)) }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentTag = AppLocaleManager.getSelectedLocaleTag(context)
    val options =
        listOf(AppLocaleManager.SYSTEM_DEFAULT_TAG to stringResource(R.string.language_system_default)) +
            AppLocaleManager.supportedLocales.map { it.languageTag to it.nativeName }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_language_picker"),
        title = { Text(stringResource(R.string.settings_language_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for ((tag, label) in options) {
                    val selected = currentTag.equals(tag, ignoreCase = true)
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("lang_option_$tag")
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    context.findActivity()?.let { activity ->
                                        AppLocaleManager.setApplicationLocale(activity, tag)
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_cancel_language"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
