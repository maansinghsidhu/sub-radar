package io.appfactory.subradar.ui.screens.auth

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.R
import io.appfactory.subradar.ui.components.MetricPill
import io.appfactory.subradar.ui.components.SwissLedgerCard
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubRadarUiState
import io.appfactory.subradar.ui.theme.LocalSubRadarAccents

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun AuthScreen(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit, modifier: Modifier = Modifier) {
    BackHandler { onAction(SubRadarAction.OpenModalScreen(null)) }
    Scaffold(
        modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true }.testTag("auth_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.auth_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { onAction(SubRadarAction.OpenModalScreen(null)) },
                        modifier = Modifier.testTag("btn_auth_back"),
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
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AuthBrandHeroCard()

            if (!state.authCapabilities.isSignInSupported) {
                FossOfflineOnlyCard(onContinueOffline = { onAction(SubRadarAction.OpenModalScreen(null)) })
            } else {
                PlayAuthCard(state = state, onAction = onAction)
                OutlinedButton(
                    onClick = { onAction(SubRadarAction.OpenModalScreen(null)) },
                    modifier = Modifier.fillMaxWidth().testTag("btn_continue_offline"),
                    enabled = !state.isAuthBusy,
                ) {
                    Text(
                        stringResource(R.string.auth_continue_offline_full),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthBrandHeroCard() {
    val accents = LocalSubRadarAccents.current
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                SubRadarEmblem(modifier = Modifier.size(56.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.auth_hero_tag), style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.auth_hero_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
            }
            Text(
                text = stringResource(R.string.auth_hero_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MetricPill(
                    text = stringResource(R.string.auth_pill_zero_bank),
                    container = accents.mintContainer,
                    content = accents.onMintContainer,
                )
                MetricPill(
                    text = stringResource(R.string.auth_pill_isolated_vault),
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun SubRadarEmblem(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val accents = LocalSubRadarAccents.current
    val surface = MaterialTheme.colorScheme.surfaceContainer
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = surface, radius = radius, center = center)
        drawCircle(color = accents.hairline, radius = radius * 0.92f, center = center, style = Stroke(2.dp.toPx()))
        drawCircle(color = primary.copy(alpha = 0.35f), radius = radius * 0.62f, center = center, style = Stroke(2f))
        drawLine(
            color = accents.hairline,
            start = Offset(center.x - radius * 0.85f, center.y),
            end = Offset(center.x + radius * 0.85f, center.y),
            strokeWidth = 1.5f,
        )
        drawLine(
            color = accents.hairline,
            start = Offset(center.x, center.y - radius * 0.85f),
            end = Offset(center.x, center.y + radius * 0.85f),
            strokeWidth = 1.5f,
        )
        drawArc(
            color = accents.mint,
            startAngle = -55f,
            sweepAngle = 80f,
            useCenter = false,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
        drawCircle(color = primary, radius = radius * 0.16f, center = center)
    }
}

@Composable
private fun FossOfflineOnlyCard(onContinueOffline: () -> Unit) {
    val accents = LocalSubRadarAccents.current
    SwissLedgerCard(modifier = Modifier.fillMaxWidth(), borderColor = accents.mint) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = accents.mint)
                Text(stringResource(R.string.auth_foss_title), style = MaterialTheme.typography.labelMedium)
            }
            Text(
                text = stringResource(R.string.auth_foss_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onContinueOffline,
                modifier = Modifier.fillMaxWidth().testTag("btn_continue_offline"),
            ) {
                Text(stringResource(R.string.action_continue_offline))
            }
        }
    }
}

@Composable
private fun PlayAuthCard(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit) {
    val context = LocalContext.current
    var isCreateMode by rememberSaveable { mutableStateOf(false) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showForgotDialog by rememberSaveable { mutableStateOf(false) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    val submitEmailAuth = {
        localError = validateAuthFields(context, email, password, isCreateMode)
        if (localError == null) {
            if (isCreateMode) {
                onAction(SubRadarAction.CreateAccountWithEmail(displayName, email, password))
            } else {
                onAction(SubRadarAction.SignInWithEmail(email, password))
            }
        }
    }

    PlayAuthFormCard(
        state = state,
        isCreateMode = isCreateMode,
        displayName = displayName,
        email = email,
        password = password,
        showPassword = showPassword,
        localError = localError,
        onSelectMode = { create ->
            isCreateMode = create
            localError = null
            onAction(SubRadarAction.ClearAuthError)
        },
        onNameChange = { displayName = it },
        onEmailChange = {
            email = it
            localError = null
        },
        onPasswordChange = {
            password = it
            localError = null
        },
        onTogglePassword = { showPassword = !showPassword },
        onForgotPassword = { showForgotDialog = true },
        onClearLocalError = { localError = null },
        onSubmit = submitEmailAuth,
        onAction = onAction,
    )

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showForgotDialog = false },
            onSend = { targetEmail ->
                onAction(SubRadarAction.SendPasswordReset(targetEmail))
                showForgotDialog = false
            },
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun PlayAuthFormCard(
    state: SubRadarUiState,
    isCreateMode: Boolean,
    displayName: String,
    email: String,
    password: String,
    showPassword: Boolean,
    localError: String?,
    onSelectMode: (Boolean) -> Unit,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onForgotPassword: () -> Unit,
    onClearLocalError: () -> Unit,
    onSubmit: () -> Unit,
    onAction: (SubRadarAction) -> Unit,
) {
    val context = LocalContext.current
    SwissLedgerCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GoogleSignInButton(
                isBusy = state.isAuthBusy,
                onClick = {
                    onClearLocalError()
                    onAction(SubRadarAction.ClearAuthError)
                    onAction(SubRadarAction.SignInWithGoogle(context))
                },
            )
            OrEmailDivider()
            AuthModeSwitcher(isCreateMode = isCreateMode, onSelectMode = onSelectMode)
            EmailPasswordFields(
                isCreateMode = isCreateMode,
                displayName = displayName,
                email = email,
                password = password,
                showPassword = showPassword,
                isBusy = state.isAuthBusy,
                onNameChange = onNameChange,
                onEmailChange = onEmailChange,
                onPasswordChange = onPasswordChange,
                onTogglePassword = onTogglePassword,
                onSubmit = onSubmit,
            )
            val errorText = localError ?: state.authErrorMessage
            if (!errorText.isNullOrBlank()) {
                AuthErrorBanner(errorText = errorText)
            }
            AuthSubmitFooter(
                isCreateMode = isCreateMode,
                isBusy = state.isAuthBusy,
                onForgotPassword = onForgotPassword,
                onSubmit = onSubmit,
            )
        }
    }
}

@Composable
private fun AuthSubmitFooter(
    isCreateMode: Boolean,
    isBusy: Boolean,
    onForgotPassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    if (!isCreateMode) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
                onClick = onForgotPassword,
                enabled = !isBusy,
                modifier = Modifier.testTag("btn_forgot_password"),
            ) {
                Text(stringResource(R.string.auth_forgot_password))
            }
        }
    }
    Button(
        onClick = onSubmit,
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().testTag("btn_auth_submit"),
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            if (isCreateMode) {
                stringResource(R.string.auth_create_account)
            } else {
                stringResource(R.string.auth_sign_in)
            },
        )
    }
}

@Composable
private fun GoogleSignInButton(isBusy: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().testTag("btn_google_sign_in"),
    ) {
        Box(
            modifier =
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onPrimary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "G",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(stringResource(R.string.auth_continue_google), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun OrEmailDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.auth_or_email),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AuthModeSwitcher(isCreateMode: Boolean, onSelectMode: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = !isCreateMode,
            onClick = { onSelectMode(false) },
            label = { Text(stringResource(R.string.auth_sign_in), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.weight(1f).testTag("auth_mode_sign_in"),
        )
        FilterChip(
            selected = isCreateMode,
            onClick = { onSelectMode(true) },
            label = {
                Text(stringResource(R.string.auth_create_account), maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            modifier = Modifier.weight(1f).testTag("auth_mode_sign_up"),
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun EmailPasswordFields(
    isCreateMode: Boolean,
    displayName: String,
    email: String,
    password: String,
    showPassword: Boolean,
    isBusy: Boolean,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    if (isCreateMode) {
        OutlinedTextField(
            value = displayName,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.auth_display_name_opt)) },
            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
            singleLine = true,
            enabled = !isBusy,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag("input_auth_name"),
        )
    }
    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text(stringResource(R.string.auth_email_label)) },
        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
        singleLine = true,
        enabled = !isBusy,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth().testTag("input_auth_email"),
    )
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.auth_password_label)) },
        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(
                onClick = onTogglePassword,
                modifier = Modifier.testTag("btn_toggle_password_visibility"),
            ) {
                Icon(
                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription =
                    if (showPassword) {
                        stringResource(R.string.cd_hide_password)
                    } else {
                        stringResource(R.string.cd_show_password)
                    },
                )
            }
        },
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        enabled = !isBusy,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        modifier = Modifier.fillMaxWidth().testTag("input_auth_password"),
    )
}

@Composable
private fun AuthErrorBanner(errorText: String) {
    val accents = LocalSubRadarAccents.current
    SwissLedgerCard(
        modifier = Modifier.fillMaxWidth().testTag("auth_error_banner"),
        borderColor = accents.vermilion,
        containerColor = accents.vermilionContainer.copy(alpha = 0.55f),
    ) {
        Text(
            text = errorText,
            style = MaterialTheme.typography.bodySmall,
            color = accents.onVermilionContainer,
            modifier = Modifier.padding(12.dp),
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ForgotPasswordDialog(initialEmail: String, onDismiss: () -> Unit, onSend: (String) -> Unit) {
    val context = LocalContext.current
    var resetEmail by rememberSaveable { mutableStateOf(initialEmail) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("dialog_forgot_password"),
        title = { Text(stringResource(R.string.auth_reset_password_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.auth_reset_password_body),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = {
                        resetEmail = it
                        validationError = null
                    },
                    label = { Text(stringResource(R.string.auth_email_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!validationError.isNullOrBlank()) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = resetEmail.trim()
                    if (!AUTH_EMAIL_REGEX.matches(trimmed)) {
                        validationError = context.getString(R.string.auth_err_invalid_email)
                    } else {
                        onSend(trimmed)
                    }
                },
            ) {
                Text(stringResource(R.string.auth_send_reset_link))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

private fun validateAuthFields(context: Context, email: String, password: String, isCreateMode: Boolean): String? {
    val trimmed = email.trim()
    return when {
        !AUTH_EMAIL_REGEX.matches(trimmed) -> context.getString(R.string.auth_err_invalid_email)
        password.isBlank() -> context.getString(R.string.auth_err_empty_password)
        isCreateMode && password.length < 6 -> context.getString(R.string.auth_err_short_password)
        else -> null
    }
}

private val AUTH_EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
