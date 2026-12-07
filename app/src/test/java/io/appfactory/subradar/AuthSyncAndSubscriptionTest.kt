package io.appfactory.subradar

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.subradar.data.local.SubRadarDatabase
import io.appfactory.subradar.data.local.toEntity
import io.appfactory.subradar.data.preferences.UserPreferencesRepository
import io.appfactory.subradar.data.repository.HouseholdAndRatesRepository
import io.appfactory.subradar.data.repository.SubscriptionRepository
import io.appfactory.subradar.domain.model.BillingCycle
import io.appfactory.subradar.domain.model.SubRadarBackupPayload
import io.appfactory.subradar.domain.model.SubscriptionCategory
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.UserPreferences
import io.appfactory.subradar.platform.AccountState
import io.appfactory.subradar.platform.AuthCapabilities
import io.appfactory.subradar.platform.AuthProvider
import io.appfactory.subradar.platform.CloudSyncStatus
import io.appfactory.subradar.platform.LocalPreviewEntitlementRepository
import io.appfactory.subradar.ui.AppRoot
import io.appfactory.subradar.ui.screens.auth.AuthScreen
import io.appfactory.subradar.ui.screens.settings.DeleteAccountStep1Dialog
import io.appfactory.subradar.ui.screens.settings.LegalDocType
import io.appfactory.subradar.ui.screens.settings.LegalDocumentDialog
import io.appfactory.subradar.ui.state.SubRadarAction
import io.appfactory.subradar.ui.state.SubRadarModalScreen
import io.appfactory.subradar.ui.state.SubRadarUiState
import io.appfactory.subradar.ui.state.SubRadarViewModel
import io.appfactory.subradar.ui.theme.AppFactoryTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.nio.file.Files
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp")
class AuthSyncAndSubscriptionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var appContext: Context
    private lateinit var database: SubRadarDatabase
    private lateinit var testScope: CoroutineScope
    private lateinit var tempDir: File
    private lateinit var prefsRepository: UserPreferencesRepository
    private lateinit var fakeAuth: FakeAccountAuthRepository
    private lateinit var fakeCloudSync: FakeCloudSyncRepository
    private lateinit var subscriptionRepository: SubscriptionRepository
    private lateinit var householdAndRatesRepository: HouseholdAndRatesRepository
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        appContext = ApplicationProvider.getApplicationContext()
        database =
            Room
                .inMemoryDatabaseBuilder(appContext, SubRadarDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        tempDir = Files.createTempDirectory("subradar-auth-sync-test").toFile()

        val prefsDataStore =
            PreferenceDataStoreFactory.create(scope = testScope) {
                File(tempDir, "prefs.preferences_pb")
            }
        val entitlementDataStore =
            PreferenceDataStoreFactory.create(scope = testScope) {
                File(tempDir, "entitlements.preferences_pb")
            }

        prefsRepository = UserPreferencesRepository(prefsDataStore)
        fakeAuth = FakeAccountAuthRepository()
        fakeCloudSync = FakeCloudSyncRepository()
        subscriptionRepository = SubscriptionRepository(database = database, preferencesRepository = prefsRepository)
        householdAndRatesRepository =
            HouseholdAndRatesRepository(database = database, preferencesRepository = prefsRepository)
        container =
            AppContainer(
                context = appContext,
                databaseOverride = database,
                preferencesOverride = prefsRepository,
                entitlementOverride = LocalPreviewEntitlementRepository(entitlementDataStore, testScope),
                authOverride = fakeAuth,
                cloudSyncOverride = fakeCloudSync,
            )
    }

    @After
    fun tearDown() {
        database.close()
        testScope.coroutineContext[Job]?.cancel()
        testScope.cancel()
        tempDir.deleteRecursively()
    }

    @Test
    fun mergeRemoteBackupPayload_addsMissingAndNewerSubscriptionsWithoutClobberingLocal() = runBlocking {
        val localOnly = sampleSub(id = "sub-local-only", name = "Local Only", amount = 12.0, updatedAt = 1_000L)
        val localNewer = sampleSub(id = "sub-local-newer", name = "Local Newer", amount = 19.99, updatedAt = 5_000L)
        val localOlder = sampleSub(id = "sub-remote-newer", name = "Old Local", amount = 10.0, updatedAt = 1_000L)
        database.subscriptionDao().upsertAll(listOf(localOnly, localNewer, localOlder).map { it.toEntity() })

        val remoteStale = sampleSub(id = "sub-local-newer", name = "Stale Remote", amount = 9.99, updatedAt = 2_000L)
        val remoteNewer = sampleSub(id = "sub-remote-newer", name = "Updated Cloud", amount = 14.99, updatedAt = 6_000L)
        val remoteMissing = sampleSub(id = "sub-remote-missing", name = "Cloud Only", amount = 7.50, updatedAt = 3_000L)
        val payload =
            SubRadarBackupPayload(
                exportedAtEpochMillis = 6_000L,
                preferences = UserPreferences(),
                subscriptions = listOf(remoteStale, remoteNewer, remoteMissing),
                priceHistory = emptyList(),
                paymentLogs = emptyList(),
                seatAllocations = emptyList(),
                fxRates = emptyList(),
            )

        val mergedCount = householdAndRatesRepository.mergeRemoteBackupPayload(payload)
        assertEquals(2, mergedCount)

        val stored = subscriptionRepository.subscriptions.first().associateBy { it.id }
        assertEquals(4, stored.size)
        assertEquals(12.0, stored.getValue("sub-local-only").amount, 0.01)
        assertEquals(19.99, stored.getValue("sub-local-newer").amount, 0.01)
        assertEquals("Local Newer", stored.getValue("sub-local-newer").name)
        assertEquals(14.99, stored.getValue("sub-remote-newer").amount, 0.01)
        assertEquals("Updated Cloud", stored.getValue("sub-remote-newer").name)
        assertEquals(7.50, stored.getValue("sub-remote-missing").amount, 0.01)
    }

    @Test
    fun viewModel_signInSyncAndSignOut_keepsLocalSubscriptionsSafe() {
        withObservedViewModel { viewModel ->
            val initialSubs = viewModel.uiState.value.subscriptions
            val initialIds = initialSubs.map { it.id }.toSet()

            viewModel.dispatch(SubRadarAction.OpenModalScreen(SubRadarModalScreen.AUTH))
            awaitCondition(viewModel) { it.activeModalScreen == SubRadarModalScreen.AUTH }

            viewModel.dispatch(SubRadarAction.SignInWithGoogle(appContext))
            val signedInState =
                awaitCondition(viewModel) {
                    it.accountState is AccountState.SignedIn &&
                        it.cloudSyncState.status == CloudSyncStatus.SYNCED &&
                        it.activeModalScreen == null
                }
            val signedIn = signedInState.accountState as AccountState.SignedIn
            assertEquals("uid-google-1", signedIn.uid)
            assertEquals(listOf("uid-google-1"), fakeCloudSync.syncCalls)
            assertEquals(CloudSyncStatus.SYNCED, signedInState.cloudSyncState.status)

            viewModel.dispatch(SubRadarAction.SyncCloudNow)
            awaitCondition(viewModel) { fakeCloudSync.syncCalls.size == 2 }

            viewModel.dispatch(SubRadarAction.SignOutAccount)
            val signedOutState =
                awaitCondition(viewModel) {
                    it.accountState == AccountState.SignedOut &&
                        it.cloudSyncState.status == CloudSyncStatus.IDLE &&
                        fakeCloudSync.resetMetadataCalls == 1
                }
            assertEquals(1, fakeAuth.signOutCalls)
            assertEquals(CloudSyncStatus.IDLE, signedOutState.cloudSyncState.status)
            assertEquals(initialIds, signedOutState.subscriptions.map { it.id }.toSet())
        }
    }

    @Test
    fun viewModel_deleteAccount_requiresRecentLogin_doesNotWipeCloudBeforeReauth_thenDeletesCleanly() {
        withObservedViewModel { viewModel ->
            viewModel.dispatch(SubRadarAction.SignInWithEmail("owner@subradar.app", "secret123"))
            val signedInState = awaitCondition(viewModel) { it.accountState is AccountState.SignedIn }
            val uid = (signedInState.accountState as AccountState.SignedIn).uid
            val localSubIds = signedInState.subscriptions.map { it.id }.toSet()

            fakeAuth.requireRecentLoginOnDelete = true
            viewModel.dispatch(SubRadarAction.ConfirmDeleteAccount)

            val reauthState = awaitCondition(viewModel) { it.pendingReauthChallenge != null }
            assertEquals(AuthProvider.EMAIL_FIREBASE, reauthState.pendingReauthChallenge?.provider)
            assertEquals("owner@subradar.app", reauthState.pendingReauthChallenge?.email)
            assertTrue(fakeCloudSync.deletedUids.isEmpty())
            assertTrue(reauthState.accountState is AccountState.SignedIn)

            viewModel.dispatch(SubRadarAction.ReauthenticateWithEmailAndDelete("secret123"))
            val deletedState =
                awaitCondition(viewModel) {
                    it.accountState == AccountState.SignedOut && it.pendingReauthChallenge == null
                }
            assertEquals(listOf("secret123"), fakeAuth.reauthEmailCalls)
            assertEquals(listOf(uid), fakeCloudSync.deletedUids)
            assertEquals(1, fakeCloudSync.resetMetadataCalls)
            assertNull(deletedState.pendingReauthChallenge)
            assertEquals(localSubIds, deletedState.subscriptions.map { it.id }.toSet())
            assertNotNull(deletedState.statusMessage)
        }
    }

    @Test
    fun authScreen_playCapabilities_rendersGoogleEmailAndOfflineEscapeHatch_andValidatesInvalidEmail() {
        val actions = mutableListOf<SubRadarAction>()
        val playState =
            SubRadarUiState(
                isLoading = false,
                authCapabilities = AuthCapabilities(
                    isSignInSupported = true,
                    isEmailAuthSupported = true,
                    isCloudSyncSupported = true,
                    isLiveFirebaseConfigured = true,
                    providerLabel = "Firebase Auth",
                ),
            )
        composeRule.setContent {
            AppFactoryTheme {
                AuthScreen(state = playState, onAction = { actions += it })
            }
        }

        composeRule.onNodeWithTag("btn_google_sign_in").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("input_auth_email").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("input_auth_password").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_continue_offline").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("input_auth_email").performScrollTo().performTextInput("invalid-email")
        composeRule.onNodeWithTag("input_auth_password").performScrollTo().performTextInput("secret123")
        composeRule.onNodeWithTag("btn_auth_submit").performScrollTo().performClick()

        composeRule.onNodeWithTag("auth_error_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Please enter a valid email address.").assertIsDisplayed()
        assertTrue(actions.none { it is SubRadarAction.SignInWithEmail })

        composeRule.onNodeWithTag("btn_continue_offline").performScrollTo().performClick()
        assertTrue(actions.contains(SubRadarAction.OpenModalScreen(null)))
    }

    @Test
    fun settingsAndSubscription_navigation_showsPlansRestoreAndDeveloperPreviewToggle() {
        composeRule.setContent {
            AppRoot(containerOverride = container)
        }
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            composeRule.onAllNodesWithText("Figma Professional", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("btn_manage_subscription"))
        composeRule.onNodeWithTag("btn_manage_subscription").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("subscription_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("plan_option_MONTHLY").performScrollTo().performClick()
        composeRule.onNodeWithText("Continue with Monthly Pro").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_restore_purchases").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Purchases checked", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("settings_screen").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("developer_preview_toggle"))
        composeRule.onNodeWithTag("developer_preview_toggle").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("pro_preview_switch").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("pro_preview_switch"))
        composeRule.onNodeWithTag("pro_preview_switch").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("PRO PREVIEW UNLOCKED").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("PRO PREVIEW UNLOCKED").assertIsDisplayed()
    }

    @Test
    fun settingsAndDialogs_exposeStudioHubPrivacyAndDeleteAccountLinks() {
        val shadowApp = Shadows.shadowOf(appContext as Application)
        composeRule.setContent {
            AppRoot(containerOverride = container)
        }
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            composeRule.onAllNodesWithText("Figma Professional", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("btn_settings_privacy_web"))
        composeRule.onNodeWithTag("btn_settings_privacy_web").assertIsDisplayed().performClick()

        val privacyIntent = shadowApp.nextStartedActivity
        assertNotNull(privacyIntent)
        assertEquals(Intent.ACTION_VIEW, privacyIntent.action)
        assertEquals(
            "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#sub-radar",
            privacyIntent.dataString,
        )
    }

    @Test
    fun legalAndDeleteDialogs_openStudioHubUrls() {
        val shadowApp = Shadows.shadowOf(appContext as Application)
        composeRule.setContent {
            AppFactoryTheme {
                LegalDocumentDialog(docType = LegalDocType.PRIVACY, onDismiss = {})
                DeleteAccountStep1Dialog(email = "user@example.com", onDismiss = {}, onContinue = {})
            }
        }

        composeRule.onNodeWithTag("btn_online_privacy_policy").assertIsDisplayed().performClick()
        val privacyIntent = shadowApp.nextStartedActivity
        assertNotNull(privacyIntent)
        assertEquals(
            "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#sub-radar",
            privacyIntent.dataString,
        )

        composeRule.onNodeWithTag("btn_online_delete_account").assertIsDisplayed().performClick()
        val deleteIntent = shadowApp.nextStartedActivity
        assertNotNull(deleteIntent)
        assertEquals(
            "https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#sub-radar",
            deleteIntent.dataString,
        )
    }

    private fun withObservedViewModel(block: (SubRadarViewModel) -> Unit) {
        val viewModel = SubRadarViewModel(container = container)
        val collectorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        collectorScope.launch { viewModel.uiState.collect {} }
        try {
            awaitCondition(viewModel) { !it.isLoading && it.subscriptions.isNotEmpty() }
            block(viewModel)
        } finally {
            collectorScope.cancel()
        }
    }

    private fun awaitCondition(
        viewModel: SubRadarViewModel,
        timeoutMs: Long = 5_000L,
        predicate: (SubRadarUiState) -> Boolean,
    ): SubRadarUiState {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper()
            val current = viewModel.uiState.value
            if (predicate(current)) return current
            Thread.sleep(15L)
        }
        ShadowLooper.idleMainLooper()
        val finalState = viewModel.uiState.value
        assertTrue("Timed out waiting for SubRadarUiState (last=$finalState)", predicate(finalState))
        return finalState
    }

    private fun sampleSub(id: String, name: String, amount: Double, updatedAt: Long): SubscriptionRecord {
        val today = LocalDate.of(2026, 6, 1).toEpochDay()
        return SubscriptionRecord(
            id = id,
            name = name,
            category = SubscriptionCategory.PRODUCTIVITY,
            amount = amount,
            currencyCode = "USD",
            billingCycle = BillingCycle.MONTHLY,
            anchorEpochDay = today,
            nextRenewalEpochDay = today + 15L,
            createdAtEpochMillis = 500L,
            updatedAtEpochMillis = updatedAt,
        )
    }
}
