package io.appfactory.subradar.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import io.appfactory.subradar.BuildConfig
import io.appfactory.subradar.R
import io.appfactory.subradar.domain.engine.BackupReportFormatter
import io.appfactory.subradar.platform.DistributionInfo
import io.appfactory.subradar.platform.ExportManager
import io.appfactory.subradar.ui.state.SubRadarUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Suppress("LongParameterList")
internal fun launchSubscriptionsCsvExport(
    context: Context,
    state: SubRadarUiState,
    scope: CoroutineScope,
    shareTitle: String,
    exportErrorMsg: String,
    onError: (String) -> Unit,
) {
    scope.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                val csv =
                    BackupReportFormatter.subscriptionsToCsv(
                        state.subscriptions,
                        state.preferences.baseCurrencyCode,
                        state.fxRates,
                    )
                ExportManager.writeTextExport(context, "subradar-subscriptions.csv", csv)
            }
        }.onSuccess { file ->
            ExportManager.shareFile(context, file, "text/csv", shareTitle)
        }.onFailure {
            onError(exportErrorMsg)
        }
    }
}

internal fun openPlayListing(context: Context) {
    if (DistributionInfo.IS_FOSS) return
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${BuildConfig.APPLICATION_ID}"))
    val webIntent =
        Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"),
        )
    runCatching { context.startActivity(marketIntent) }.onFailure { runCatching { context.startActivity(webIntent) } }
}

internal fun shareSubRadarApp(context: Context) {
    val storeUrl =
        if (DistributionInfo.IS_FOSS) {
            "https://github.com/maansinghsidhu/northfield-software-ltd"
        } else {
            "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
        }
    val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                context.getString(R.string.share_app_text, storeUrl),
            )
        }
    runCatching {
        context.startActivity(
            Intent.createChooser(shareIntent, context.getString(R.string.share_app_chooser)),
        )
    }
}

internal fun sendFeedbackEmail(context: Context) {
    val mailIntent =
        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:maanindersinghsidhu@gmail.com")).apply {
            putExtra(
                Intent.EXTRA_SUBJECT,
                context.getString(
                    R.string.feedback_email_subject,
                    BuildConfig.VERSION_NAME,
                    DistributionInfo.CHANNEL,
                ),
            )
        }
    runCatching { context.startActivity(mailIntent) }.onFailure { shareSubRadarApp(context) }
}
