package io.appfactory.subradar.ui

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.subradar.AppContainer
import io.appfactory.subradar.data.local.SubRadarDatabase
import io.appfactory.subradar.data.preferences.UserPreferencesRepository
import io.appfactory.subradar.platform.LocalPreviewEntitlementRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp")
class AppRootFlowUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var database: SubRadarDatabase
    private lateinit var testScope: CoroutineScope
    private lateinit var tempDir: File
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database =
            Room
                .inMemoryDatabaseBuilder(context, SubRadarDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        tempDir = Files.createTempDirectory("subradar-ui-test").toFile()

        val prefsDataStore =
            PreferenceDataStoreFactory.create(scope = testScope) {
                File(tempDir, "prefs.preferences_pb")
            }
        val entitlementDataStore =
            PreferenceDataStoreFactory.create(scope = testScope) {
                File(tempDir, "entitlements.preferences_pb")
            }
        container =
            AppContainer(
                context = context,
                databaseOverride = database,
                preferencesOverride = UserPreferencesRepository(prefsDataStore),
                entitlementOverride = LocalPreviewEntitlementRepository(entitlementDataStore, testScope),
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
    fun freeFlow_validatesInvalidInputAddsSubscriptionAndSearchesBills() {
        composeRule.setContent {
            AppRoot(containerOverride = container)
        }
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            composeRule.onAllNodesWithText("Figma Professional", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Toggle monthly <-> annual KPI period
        composeRule.onNodeWithTag("toggle_burn_period").performClick()
        composeRule.onNodeWithText("ANNUALIZED COMMITMENT").assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_burn_period").performClick()
        composeRule.onNodeWithText("MONTHLY BURN LEDGER").assertIsDisplayed()

        // Open Add sheet and verify validation catches empty input cleanly
        composeRule.onNodeWithTag("fab_add_subscription").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("btn_save_subscription").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Add Subscription or Trial").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_save_subscription").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("editor_validation_error").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("editor_validation_error").assertIsDisplayed()

        // Enter valid subscription and save
        composeRule.onNodeWithTag("input_sub_name").performScrollTo().performTextInput("Fastmail")
        composeRule.onNodeWithTag("input_sub_amount").performScrollTo().performTextInput("5.00")
        composeRule.onNodeWithTag("btn_save_subscription").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_bills").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("bills_search_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("bills_search_input").performTextInput("Fast")
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            composeRule.onAllNodesWithText("Fastmail").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Fastmail").assertIsDisplayed()
    }

    @Test
    fun proPreviewToggle_unlocksAllProToolsAndDowngradesCleanly() {
        composeRule.setContent {
            AppRoot(containerOverride = container)
        }
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            composeRule.onAllNodesWithText("Figma Professional", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Verify Free Pro Lab teaser
        composeRule.onNodeWithTag("nav_pro_lab").performClick()
        composeRule.onNodeWithTag("btn_unlock_pro_preview").assertIsDisplayed()

        // Toggle Pro Preview ON in Settings (inside collapsible Developer & Preview Options)
        composeRule.onNodeWithTag("nav_settings").performClick()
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

        // Exercise all 4 Pro Lab tabs
        composeRule.onNodeWithTag("nav_pro_lab").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("pro_savings_simulator").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pro_tab_inflation").performClick()
        composeRule.onNodeWithText("CUMULATIVE PRICE-HIKE TRACKER").assertIsDisplayed()
        composeRule.onNodeWithTag("pro_tab_seats").performClick()
        composeRule.onNodeWithText("PLAN COST SPLIT").assertIsDisplayed()
        composeRule.onNodeWithTag("pro_tab_reports").performClick()
        composeRule.onNodeWithText("AES-256-GCM ENCRYPTED VAULT").assertIsDisplayed()

        // Downgrade back to Free and verify graceful reversion
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("developer_preview_toggle"))
        composeRule.onNodeWithTag("developer_preview_toggle").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("pro_preview_switch").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("pro_preview_switch"))
        composeRule.onNodeWithTag("pro_preview_switch").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("FREE TIER ACTIVE").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_pro_lab").performClick()
        composeRule.onNodeWithTag("btn_unlock_pro_preview").assertIsDisplayed()
    }

    @Test
    fun darkModeAndClearAll_rendersEmptyStatesSafely() {
        composeRule.setContent {
            AppRoot(containerOverride = container)
        }
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            composeRule.onAllNodesWithText("Figma Professional", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasText("Dark"))
        composeRule.onNodeWithText("Dark").performClick()
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasText("Clear All Subscriptions"))
        composeRule.onNodeWithTag("btn_clear_all_subscriptions").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("btn_confirm_destructive").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_confirm_destructive").performClick()

        composeRule.onNodeWithTag("nav_radar").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            composeRule.onAllNodesWithText("No renewals match this window").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("No renewals match this window").assertIsDisplayed()
    }

    @Test
    fun editExistingTrial_togglingTrialOff_savesAsActiveSubscription() {
        composeRule.setContent {
            AppRoot(containerOverride = container)
        }
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            composeRule.onAllNodesWithText("Figma Professional", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("sub_card_sub-figma-trial").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("detail_edit").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_edit").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("switch_free_trial").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule
            .onNodeWithTag("switch_free_trial")
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithTag("btn_save_subscription").performSemanticsAction(SemanticsActions.OnClick)

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Saved Figma Professional").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_bills").performClick()
        composeRule.onNodeWithTag("bills_status_FREE_TRIAL").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Figma Professional").fetchSemanticsNodes().isEmpty())
    }
}
