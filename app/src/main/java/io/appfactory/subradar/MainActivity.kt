package io.appfactory.subradar

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.appfactory.subradar.platform.AppLocaleManager
import io.appfactory.subradar.platform.RenewalNotificationHelper
import io.appfactory.subradar.ui.AppRoot

class MainActivity : ComponentActivity() {
    private var launchAction by mutableStateOf<String?>(null)
    private var targetSubscriptionId by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            consumeIntent(intent)
        }
        setContent {
            AppRoot(
                initialShortcutAction = launchAction,
                initialSubscriptionId = targetSubscriptionId,
                onInitialIntentConsumed = {
                    launchAction = null
                    targetSubscriptionId = null
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeIntent(intent)
    }

    private fun consumeIntent(intent: Intent?) {
        launchAction = intent?.action
        targetSubscriptionId = intent?.getStringExtra(RenewalNotificationHelper.EXTRA_SUBSCRIPTION_ID)
    }
}
