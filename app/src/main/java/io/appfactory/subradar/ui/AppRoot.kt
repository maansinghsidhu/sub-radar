package io.appfactory.subradar.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.subradar.AppContainer
import io.appfactory.subradar.R
import io.appfactory.subradar.SubRadarApplication
import io.appfactory.subradar.domain.model.DarkModePreference
import io.appfactory.subradar.platform.AppTier
import io.appfactory.subradar.platform.RenewalNotificationHelper
import io.appfactory.subradar.platform.SubRadarWidgetUpdater
import io.appfactory.subradar.ui.components.MetricPill
import io.appfactory.subradar.ui.screens.auth.AuthScreen
import io.appfactory.subradar.ui.screens.bills.BillsScreen
import io.appfactory.subradar.ui.screens.prolab.ProLabScreen
import io.appfactory.subradar.ui.screens.radar.RadarScreen
import io.appfactory.subradar.ui.screens.settings.SettingsScreen
import io.appfactory.subradar.ui.screens.subscription.SubscriptionScreen
import io.appfactory.subradar.ui.sheets.AddEditSubscriptionSheet
import io.appfactory.subradar.ui.sheets.SubscriptionDetailSheet
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubRadarDestination
import io.appfactory.subradar.ui.state.SubRadarModalScreen
import io.appfactory.subradar.ui.state.SubRadarUiState
import io.appfactory.subradar.ui.state.SubRadarViewModel
import io.appfactory.subradar.ui.theme.LocalSubRadarAccents
import io.appfactory.subradar.ui.theme.SubRadarTheme
import android.graphics.Color as AndroidColor

@Composable
fun AppRoot(
    modifier: Modifier = Modifier,
    initialShortcutAction: String? = null,
    initialSubscriptionId: String? = null,
    onInitialIntentConsumed: () -> Unit = {},
    containerOverride: AppContainer? = null,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val container =
        remember(appContext, containerOverride) {
            containerOverride
                ?: (appContext as? SubRadarApplication)?.container
                ?: AppContainer(appContext)
        }
    val viewModel: SubRadarViewModel =
        viewModel(
            factory =
            SubRadarViewModel.factory(
                container = container,
                onWidgetRefresh = { SubRadarWidgetUpdater.refreshAsync(appContext) },
                onAlertsEvaluated = { alerts -> RenewalNotificationHelper.showDueAlerts(appContext, alerts) },
            ),
        )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    AppIntentEffects(
        initialShortcutAction = initialShortcutAction,
        initialSubscriptionId = initialSubscriptionId,
        onInitialIntentConsumed = onInitialIntentConsumed,
        statusMessage = state.statusMessage,
        errorMessage = state.errorMessage,
        snackbarHostState = snackbarHostState,
        onAction = viewModel::dispatch,
    )

    val useDarkTheme =
        when (state.preferences.darkModePreference) {
            DarkModePreference.SYSTEM -> isSystemInDarkTheme()
            DarkModePreference.LIGHT -> false
            DarkModePreference.DARK -> true
        }

    SystemBarsEdgeToEdgeEffect(useDarkTheme = useDarkTheme)

    SubRadarTheme(
        darkTheme = useDarkTheme,
        dynamicColor = state.preferences.dynamicColorEnabled,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (state.activeModalScreen) {
                SubRadarModalScreen.AUTH -> AuthScreen(state = state, onAction = viewModel::dispatch)
                SubRadarModalScreen.SUBSCRIPTION_PLANS ->
                    SubscriptionScreen(state = state, onAction = viewModel::dispatch)
                null ->
                    AppRootScaffold(
                        state = state,
                        snackbarHostState = snackbarHostState,
                        onAction = viewModel::dispatch,
                        modifier = modifier,
                    )
            }
            if (state.activeModalScreen != null) {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp),
                )
            }
        }
        AppRootSheets(state = state, onAction = viewModel::dispatch)
    }
}

@Composable
private fun AppIntentEffects(
    initialShortcutAction: String?,
    initialSubscriptionId: String?,
    onInitialIntentConsumed: () -> Unit,
    statusMessage: String?,
    errorMessage: String?,
    snackbarHostState: SnackbarHostState,
    onAction: (SubRadarAction) -> Unit,
) {
    LaunchedEffect(initialShortcutAction, initialSubscriptionId) {
        var consumed = false
        when (initialShortcutAction) {
            "io.appfactory.subradar.ACTION_ADD_TRIAL" -> {
                onAction(SubRadarAction.OpenEditor(startAsTrial = true))
                consumed = true
            }
            "io.appfactory.subradar.ACTION_ADD_SUBSCRIPTION" -> {
                onAction(SubRadarAction.OpenEditor(startAsTrial = false))
                consumed = true
            }
        }
        if (!initialSubscriptionId.isNullOrBlank()) {
            onAction(SubRadarAction.OpenDetail(initialSubscriptionId))
            consumed = true
        }
        if (consumed) {
            onInitialIntentConsumed()
        }
    }

    LaunchedEffect(statusMessage, errorMessage) {
        val message = errorMessage ?: statusMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            onAction(SubRadarAction.DismissMessages)
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AppRootScaffold(
    state: SubRadarUiState,
    snackbarHostState: SnackbarHostState,
    onAction: (SubRadarAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val barInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    Scaffold(
        modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
        contentWindowInsets = barInsets,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AppRootTopBar(
                appTier = state.appTier,
                windowInsets = barInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
            )
        },
        bottomBar = {
            AppRootBottomBar(
                activeTab = state.activeTab,
                onSelectTab = { onAction(SubRadarAction.SelectTab(it)) },
                windowInsets = barInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            )
        },
        floatingActionButton = {
            if (state.activeTab == SubRadarDestination.RADAR || state.activeTab == SubRadarDestination.BILLS) {
                FloatingActionButton(
                    onClick = { onAction(SubRadarAction.OpenEditor()) },
                    modifier = Modifier.testTag("fab_add_subscription"),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_add_subscription_or_trial),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (state.activeTab) {
                SubRadarDestination.RADAR -> RadarScreen(state = state, onAction = onAction)
                SubRadarDestination.BILLS -> BillsScreen(state = state, onAction = onAction)
                SubRadarDestination.PRO_LAB -> ProLabScreen(state = state, onAction = onAction)
                SubRadarDestination.SETTINGS -> SettingsScreen(state = state, onAction = onAction)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRootTopBar(appTier: AppTier, windowInsets: WindowInsets) {
    val accents = LocalSubRadarAccents.current
    TopAppBar(
        windowInsets = windowInsets,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.width(10.dp))
                MetricPill(
                    text =
                    if (appTier == AppTier.PRO) {
                        stringResource(R.string.tier_badge_pro)
                    } else {
                        stringResource(R.string.tier_badge_offline)
                    },
                    container =
                    if (appTier == AppTier.PRO) {
                        accents.mintContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    content =
                    if (appTier == AppTier.PRO) {
                        accents.onMintContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

@Composable
private fun AppRootBottomBar(
    activeTab: SubRadarDestination,
    onSelectTab: (SubRadarDestination) -> Unit,
    windowInsets: WindowInsets,
) {
    NavigationBar(windowInsets = windowInsets) {
        SubRadarDestination.entries.forEach { dest ->
            val destLabel = stringResource(dest.labelRes)
            NavigationBarItem(
                selected = activeTab == dest,
                onClick = { onSelectTab(dest) },
                icon = { Icon(iconForDestination(dest), contentDescription = destLabel) },
                label = {
                    Text(
                        text = destLabel,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.testTag(dest.testTag),
            )
        }
    }
}

@Composable
private fun AppRootSheets(state: SubRadarUiState, onAction: (SubRadarAction) -> Unit) {
    state.editorDraft?.let { draft ->
        AddEditSubscriptionSheet(
            draft = draft,
            fxRates = state.fxRates,
            errorMessage = state.errorMessage,
            onAction = onAction,
        )
    }

    state.detailSubscriptionId?.let { detailId ->
        val target = state.subscriptions.firstOrNull { it.id == detailId }
        if (target != null) {
            SubscriptionDetailSheet(
                subscription = target,
                baseCurrencyCode = state.preferences.baseCurrencyCode,
                rates = state.fxRates,
                appTier = state.appTier,
                priceHikeSummary = state.priceHikeSummaries[target.id],
                paymentLogs = state.paymentLogs,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun SystemBarsEdgeToEdgeEffect(useDarkTheme: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    val componentActivity = context.findComponentActivity()
    if (!view.isInEditMode) {
        DisposableEffect(componentActivity, view, useDarkTheme) {
            val barStyle =
                SystemBarStyle.auto(
                    lightScrim = AndroidColor.TRANSPARENT,
                    darkScrim = AndroidColor.TRANSPARENT,
                ) { useDarkTheme }
            componentActivity?.enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            (componentActivity?.window ?: (view.context as? Activity)?.window)?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
            onDispose {}
        }
    }
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

private fun iconForDestination(dest: SubRadarDestination): ImageVector = when (dest) {
    SubRadarDestination.RADAR -> Icons.Rounded.Radar
    SubRadarDestination.BILLS -> Icons.AutoMirrored.Rounded.ReceiptLong
    SubRadarDestination.PRO_LAB -> Icons.Rounded.AutoGraph
    SubRadarDestination.SETTINGS -> Icons.Rounded.Settings
}
