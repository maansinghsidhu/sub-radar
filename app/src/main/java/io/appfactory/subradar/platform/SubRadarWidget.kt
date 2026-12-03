package io.appfactory.subradar.platform

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.appfactory.subradar.MainActivity
import io.appfactory.subradar.R
import io.appfactory.subradar.data.local.SubRadarDatabase
import io.appfactory.subradar.data.local.toDomain
import io.appfactory.subradar.data.preferences.UserPreferencesRepository
import io.appfactory.subradar.domain.engine.BurnRateAnalyzer
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.model.BurnRateSummary
import io.appfactory.subradar.domain.model.FxRateEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class SubRadarWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val database = SubRadarDatabase.getInstance(context)
        val prefs = UserPreferencesRepository(context).current()
        val subscriptions = database.subscriptionDao().getAll().map { it.toDomain() }
        val rateMap = CurrencyNormalizer.defaultRateMap().toMutableMap()
        database.fxRateDao().getAll().forEach { rateMap[it.currencyCode] = it.toDomain() }
        val summary =
            BurnRateAnalyzer.analyze(
                subscriptions = subscriptions,
                baseCurrencyCode = prefs.baseCurrencyCode,
                rates = rateMap,
                today = LocalDate.now(),
            )
        val localizedContext = AppLocaleManager.localizedContext(context)
        provideContent {
            GlanceTheme {
                WidgetSurface(
                    context = localizedContext,
                    summary = summary,
                    rates = rateMap,
                )
            }
        }
    }
}

@Composable
private fun WidgetSurface(context: Context, summary: BurnRateSummary, rates: Map<String, FxRateEntry>) {
    val openAppIntent = Intent(context, MainActivity::class.java)
    val upcomingItems = summary.upcoming7Days.take(4)

    Column(
        modifier =
        GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .clickable(actionStartActivity(openAppIntent))
            .padding(14.dp),
    ) {
        WidgetHeader(context = context, summary = summary, rates = rates)
        Spacer(modifier = GlanceModifier.height(8.dp))
        if (upcomingItems.isEmpty()) {
            Text(
                text = context.getString(R.string.widget_empty),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
            )
        } else {
            upcomingItems.forEach { item ->
                WidgetUpcomingRow(context = context, item = item, rates = rates)
            }
        }
    }
}

@Composable
private fun WidgetHeader(context: Context, summary: BurnRateSummary, rates: Map<String, FxRateEntry>) {
    val urgentCount = summary.urgentTrials.size
    val formattedBurn =
        CurrencyNormalizer.formatMoney(
            amount = summary.currentMonthlyBurn,
            currencyCode = summary.baseCurrencyCode,
            rates = rates,
        )
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = context.getString(R.string.widget_header_title),
                style =
                TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                text = context.getString(R.string.widget_burn_mo, formattedBurn),
                style =
                TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
        if (urgentCount > 0) {
            Text(
                text = context.getString(R.string.widget_trial_alert_count, urgentCount),
                style =
                TextStyle(
                    color = GlanceTheme.colors.error,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}

@Composable
private fun WidgetUpcomingRow(
    context: Context,
    item: io.appfactory.subradar.domain.model.UpcomingRenewalItem,
    rates: Map<String, FxRateEntry>,
) {
    val dueLabel =
        when {
            item.daysRemaining <= 0L -> context.getString(R.string.widget_due_today)
            item.daysRemaining == 1L -> context.getString(R.string.widget_due_tomorrow)
            else -> context.getString(R.string.widget_due_in_days, item.daysRemaining.toInt())
        }
    val tagPrefix = if (item.isFreeTrialExpiry) context.getString(R.string.widget_trial_prefix) else ""
    val itemColor = if (item.isUrgentTrial) GlanceTheme.colors.error else GlanceTheme.colors.onSurface
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$tagPrefix${item.subscription.name} ($dueLabel)",
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(color = itemColor, fontSize = 12.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
        Text(
            text = CurrencyNormalizer.formatMoney(item.subscription.amount, item.subscription.currencyCode, rates),
            style =
            TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

class SubRadarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SubRadarWidget()
}

object SubRadarWidgetUpdater {
    fun refreshAsync(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                SubRadarWidget().updateAll(appContext)
            }
        }
    }
}
