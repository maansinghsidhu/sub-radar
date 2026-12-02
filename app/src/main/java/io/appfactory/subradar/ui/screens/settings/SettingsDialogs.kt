package io.appfactory.subradar.ui.screens.settings

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.platform.AccountState
import io.appfactory.subradar.platform.AuthProvider
import io.appfactory.subradar.ui.state.PendingReauthChallenge
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubRadarUiState

internal enum class PendingDestructiveAction {
    CLEAR_SUBSCRIPTIONS,
    RESET_DEMO,
    CLEAR_CACHE,
}

enum class LegalDocType(val title: String) {
    PRIVACY("Privacy Policy"),
    TERMS("Terms of Service"),
    LICENSES("Open-Source Licenses"),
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
    onDismissFx: () -> Unit,
    onSaveFx: (String, Double) -> Unit,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onUpdateDeleteStep: (Int) -> Unit,
    onConfirmDeleteAccount: () -> Unit,
    onDismissDestructive: () -> Unit,
    onConfirmDestructive: (PendingDestructiveAction) -> Unit,
    onDismissLegal: () -> Unit,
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
    if (deleteStep == 1) {
        DeleteAccountStep1Dialog(
            email = signedIn?.email.orEmpty(),
            onDismiss = { onUpdateDeleteStep(0) },
            onContinue = { onUpdateDeleteStep(2) },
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
        LegalDocumentDialog(docType = doc, onDismiss = onDismissLegal)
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
                    "Clear All Subscriptions?",
                    "This removes all subscriptions, price history, payment logs, and seat splits on this device.",
                    "Clear All",
                )
            PendingDestructiveAction.RESET_DEMO ->
                Triple(
                    "Restore Demo Catalog?",
                    "This replaces your current subscriptions with the starter sample catalog.",
                    "Reset Demo",
                )
            PendingDestructiveAction.CLEAR_CACHE ->
                Triple(
                    "Clear Export Cache?",
                    "Removes temporary CSV, PDF, and vault files stored in app cache.",
                    "Clear Cache",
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

@Composable
fun LogoutConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("dialog_logout_confirm"),
        title = { Text("Log Out of Cloud Sync?") },
        text = {
            Text(
                text =
                "Your subscriptions, payment logs, and preferences stay safely on this device. " +
                    "Cloud backup will pause until you sign back in.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("btn_confirm_logout"),
            ) {
                Text("Log Out")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun DeleteAccountStep1Dialog(email: String, onDismiss: () -> Unit, onContinue: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("dialog_delete_step1"),
        title = { Text("Delete Cloud Account?") },
        text = {
            Text(
                text =
                "This will permanently delete your SubRadar cloud account (${email.ifBlank { "current user" }}) " +
                    "and all synced backups in the cloud. Your local on-device subscriptions remain offline " +
                    "unless you clear them separately.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("btn_delete_step1_continue"),
            ) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun DeleteAccountStep2Dialog(isBusy: Boolean, onDismiss: () -> Unit, onConfirmDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        modifier = Modifier.testTag("dialog_delete_step2"),
        title = { Text("Final Confirmation") },
        text = {
            Text(
                text =
                "Are you sure you want to permanently delete your cloud account and synced backups? " +
                    "This action cannot be undone.",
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
                Text(if (isBusy) "Deleting..." else "Delete Permanently")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Keep Account") }
        },
    )
}

@Composable
fun ReauthenticateForDeleteDialog(
    challenge: PendingReauthChallenge,
    isBusy: Boolean,
    activity: Activity?,
    onDismiss: () -> Unit,
    onReauthGoogle: () -> Unit,
    onReauthEmail: (String) -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }
    val isGoogle = challenge.provider == AuthProvider.GOOGLE_FIREBASE

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        modifier = Modifier.testTag("dialog_reauth_delete"),
        title = { Text("Verify Your Sign-In") },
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
                        validationError = "Enter your password to confirm deletion."
                    } else {
                        onReauthEmail(password)
                    }
                },
            ) {
                Text(
                    when {
                        isBusy -> "Verifying..."
                        isGoogle -> "Verify with Google"
                        else -> "Verify & Delete"
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Cancel") }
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
                    text = "Account: ${challenge.email}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                label = { Text("Confirm Password") },
                singleLine = true,
                visualTransformation =
                if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = onTogglePassword) {
                        Icon(
                            imageVector =
                            if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Toggle password visibility",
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
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun EditFxRateDialog(entry: FxRateEntry, onDismiss: () -> Unit, onSave: (Double) -> Unit) {
    var rateText by rememberSaveable(entry.currencyCode) { mutableStateOf(entry.unitsPerUsd.toString()) }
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

@Composable
fun LegalDocumentDialog(docType: LegalDocType, onDismiss: () -> Unit) {
    val bodyText =
        when (docType) {
            LegalDocType.PRIVACY ->
                "SubRadar stores your subscriptions, trial alerts, payment logs, and household splits locally " +
                    "on your device in an encrypted-capable SQLite ledger.\n\n" +
                    "• Zero Bank Logins: SubRadar never asks for banking credentials or email scraping access.\n" +
                    "• FOSS Edition: Contains zero analytics, zero telemetry, and zero internet permission.\n" +
                    "• Google Play Cloud Sync (Optional): Only if you choose to sign in with Google or Email, " +
                    "your ledger backup and preferences are stored under your private user ID inside SubRadar's " +
                    "isolated Firebase tenant (sub-radar-c4yr3) and named Firestore database (sub-radar). " +
                    "You can export your data, log out, or permanently delete your cloud account at any time " +
                    "from Settings."
            LegalDocType.TERMS ->
                "SubRadar is a personal subscription and recurring bill tracking tool provided under the " +
                    "Apache License 2.0.\n\n" +
                    "• Financial Estimates: Burn-rate totals, FX conversions, and savings simulations are " +
                    "informational estimates based on the amounts and offline exchange rates you configure.\n" +
                    "• Your Data, Your Control: You are responsible for keeping local backups or passwords for " +
                    "AES-256-GCM encrypted vault files.\n" +
                    "• Billing: Optional Google Play subscriptions are managed through your Google Play account."
            LegalDocType.LICENSES ->
                "SubRadar is open-source software (Apache License 2.0) built with:\n\n" +
                    "• Kotlin & kotlinx.coroutines / kotlinx.serialization (Apache 2.0)\n" +
                    "• Jetpack Compose, Material 3, Navigation & Glance (Apache 2.0)\n" +
                    "• AndroidX Room, DataStore & WorkManager (Apache 2.0)\n" +
                    "• Play Edition only: AndroidX Credentials & Firebase Android SDK (Apache 2.0)"
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(docType.title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(bodyText, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        },
    )
}
