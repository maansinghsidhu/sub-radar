package io.appfactory.subradar.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import io.appfactory.subradar.R
import io.appfactory.subradar.domain.engine.BurnRateAnalyzer
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.engine.RecurrenceEngine
import io.appfactory.subradar.domain.model.BillingCycle
import io.appfactory.subradar.domain.model.BurnRateSummary
import io.appfactory.subradar.domain.model.CategorySpend
import io.appfactory.subradar.domain.model.DailyRenewalBucket
import io.appfactory.subradar.domain.model.FxRateEntry
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import io.appfactory.subradar.ui.theme.LocalSubRadarAccents
import io.appfactory.subradar.ui.theme.tabular
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SwissLedgerCard(
    modifier: Modifier = Modifier,
    borderColor: Color = LocalSubRadarAccents.current.hairline,
    containerColor: Color = LocalSubRadarAccents.current.elevatedCard,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier =
        modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        ),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BurnRateHeroCard(
    summary: BurnRateSummary,
    rates: Map<String, FxRateEntry>,
    showAnnual: Boolean,
    onTogglePeriod: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = LocalSubRadarAccents.current
    val kpiAmount = if (showAnnual) summary.currentAnnualBurn else summary.currentMonthlyBurn
    val periodSuffix =
        if (showAnnual) {
            stringResource(R.string.cycle_short_yearly)
        } else {
            stringResource(R.string.cycle_short_monthly)
        }

    SwissLedgerCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            HeroHeaderRow(showAnnual = showAnnual, onTogglePeriod = onTogglePeriod)

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedContent(
                targetState = Pair(kpiAmount, periodSuffix),
                label = "burn_kpi_roll",
            ) { (amount, suffix) ->
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = CurrencyNormalizer.formatMoney(amount, summary.baseCurrencyCode, rates),
                        style = MaterialTheme.typography.displayMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("hero_burn_amount"),
                    )
                    Text(
                        text = suffix,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 5.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MetricPill(
                    text = stringResource(R.string.burn_active_paid_count, summary.activePaidCount),
                    container = accents.mintContainer,
                    content = accents.onMintContainer,
                )
                if (summary.activeTrialCount > 0) {
                    val trialDelta =
                        CurrencyNormalizer.formatMoney(
                            summary.trialPendingMonthlyIncrease,
                            summary.baseCurrencyCode,
                            rates,
                        )
                    MetricPill(
                        text = stringResource(R.string.burn_trials_pending, summary.activeTrialCount, trialDelta),
                        container = accents.vermilionContainer,
                        content = accents.onVermilionContainer,
                    )
                }
            }

            if (summary.categoryBreakdown.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                CategoryAllocationCanvasBar(categories = summary.categoryBreakdown)
                Spacer(modifier = Modifier.height(10.dp))
                CategoryLegendRow(categories = summary.categoryBreakdown)
            }
        }
    }
}

@Composable
private fun HeroHeaderRow(showAnnual: Boolean, onTogglePeriod: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text =
            if (showAnnual) {
                stringResource(R.string.burn_header_annual)
            } else {
                stringResource(R.string.burn_header_monthly)
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
        )
        Box(
            modifier =
            Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("toggle_burn_period")
                .clickable(onClick = onTogglePeriod),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text =
                    if (showAnnual) {
                        stringResource(R.string.burn_toggle_annual)
                    } else {
                        stringResource(R.string.burn_toggle_monthly)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryLegendRow(categories: List<CategorySpend>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        categories.take(4).forEach { cat ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(cat.category.accentHex)),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text =
                    stringResource(
                        R.string.category_legend_item,
                        stringResource(cat.category.shortLabelRes),
                        cat.sharePercent.toInt(),
                    ),
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CategoryAllocationCanvasBar(categories: List<CategorySpend>, modifier: Modifier = Modifier) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(999.dp)),
    ) {
        drawRect(color = trackColor, size = size)
        val total = categories.sumOf { it.monthlyNormalized }.coerceAtLeast(0.01)
        val gapPx = 3.dp.toPx()
        val usableWidth = (size.width - gapPx * (categories.size - 1).coerceAtLeast(0)).coerceAtLeast(1f)
        val isRtl = layoutDirection == LayoutDirection.Rtl
        var xCursor = if (isRtl) size.width else 0f
        categories.forEach { cat ->
            val segWidth = ((cat.monthlyNormalized / total).toFloat() * usableWidth).coerceAtLeast(4f)
            val leftX = if (isRtl) xCursor - segWidth else xCursor
            drawRoundRect(
                color = Color(cat.category.accentHex),
                topLeft = Offset(leftX, 0f),
                size = Size(segWidth, size.height),
                cornerRadius = CornerRadius(6f, 6f),
            )
            xCursor = if (isRtl) xCursor - segWidth - gapPx else xCursor + segWidth + gapPx
        }
    }
}

@Composable
fun ThirtyDayCalendarStrip(
    buckets: List<DailyRenewalBucket>,
    selectedEpochDay: Long?,
    onSelectDay: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = LocalSubRadarAccents.current
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val dayMonthFormatter = DateTimeFormatter.ofPattern("MMM d", locale)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.radar_strip_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (selectedEpochDay != null) {
                val dateLabel = LocalDate.ofEpochDay(selectedEpochDay).format(dayMonthFormatter)
                Box(
                    modifier =
                    Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("radar_strip_filtered")
                        .clickable { onSelectDay(selectedEpochDay) },
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(
                        text = stringResource(R.string.radar_strip_filtered, dateLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(buckets, key = { _, bucket -> bucket.epochDay }) { index, bucket ->
                CalendarDayTile(
                    index = index,
                    bucket = bucket,
                    isSelected = bucket.epochDay == selectedEpochDay,
                    accents = accents,
                    onClick = { onSelectDay(bucket.epochDay) },
                )
            }
        }
    }
}

private data class CalendarTileColors(val border: Color, val background: Color, val indicator: Color)

@Composable
private fun rememberCalendarTileColors(
    hasItems: Boolean,
    hasTrialExpiry: Boolean,
    isSelected: Boolean,
    accents: io.appfactory.subradar.ui.theme.SubRadarAccents,
): CalendarTileColors {
    val border =
        when {
            isSelected -> MaterialTheme.colorScheme.primary
            hasTrialExpiry -> accents.vermilion
            hasItems -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else -> accents.hairline
        }
    val background =
        when {
            isSelected -> MaterialTheme.colorScheme.primaryContainer
            hasTrialExpiry -> accents.vermilionContainer.copy(alpha = 0.4f)
            else -> accents.elevatedCard
        }
    val indicator =
        when {
            hasTrialExpiry -> accents.vermilion
            hasItems -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }
    return CalendarTileColors(border = border, background = background, indicator = indicator)
}

@Composable
private fun CalendarDayTile(
    index: Int,
    bucket: DailyRenewalBucket,
    isSelected: Boolean,
    accents: io.appfactory.subradar.ui.theme.SubRadarAccents,
    onClick: () -> Unit,
) {
    val date = LocalDate.ofEpochDay(bucket.epochDay)
    val colors =
        rememberCalendarTileColors(
            hasItems = bucket.items.isNotEmpty(),
            hasTrialExpiry = bucket.hasTrialExpiry,
            isSelected = isSelected,
            accents = accents,
        )
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val weekdayFormatter = DateTimeFormatter.ofPattern("EEE", locale)

    Surface(
        modifier =
        Modifier
            .widthIn(min = 58.dp)
            .testTag("calendar_day_$index")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = colors.background,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text =
                if (index == 0) {
                    stringResource(R.string.calendar_today)
                } else {
                    date.format(weekdayFormatter).uppercase(locale)
                },
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                color =
                if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier =
                Modifier
                    .height(6.dp)
                    .fillMaxWidth(0.75f)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.indicator),
            )
        }
    }
}

@Composable
fun SubscriptionLedgerCard(
    subscription: SubscriptionRecord,
    baseCurrencyCode: String,
    rates: Map<String, FxRateEntry>,
    hapticsEnabled: Boolean,
    onOpenDetail: () -> Unit,
    onMarkPaid: () -> Unit,
    onSnooze: () -> Unit,
    modifier: Modifier = Modifier,
    inflationPercentBadge: Double? = null,
) {
    val accents = LocalSubRadarAccents.current
    val haptic = LocalHapticFeedback.current
    val currentMarkPaid by rememberUpdatedState(onMarkPaid)
    val dismissState =
        rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                if (value == SwipeToDismissBoxValue.StartToEnd) {
                    if (hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    currentMarkPaid()
                    false
                } else {
                    false
                }
            },
        )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.fillMaxWidth().testTag("sub_card_${subscription.id}"),
        enableDismissFromEndToStart = false,
        backgroundContent = {
            val isArmed = dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd
            val bgColor by animateColorAsState(
                targetValue = if (isArmed) accents.mint else accents.mintContainer,
                label = "swipe_mint_bg",
            )
            val contentColor = if (isArmed) MaterialTheme.colorScheme.onSecondary else accents.onMintContainer
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = MaterialTheme.shapes.medium,
                color = bgColor,
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.cd_mark_paid),
                        tint = contentColor,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.swipe_to_log_payment),
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor,
                    )
                }
            }
        },
    ) {
        LedgerCardBody(
            subscription = subscription,
            baseCurrencyCode = baseCurrencyCode,
            rates = rates,
            inflationPercentBadge = inflationPercentBadge,
            onOpenDetail = onOpenDetail,
            onMarkPaid = onMarkPaid,
            onSnooze = onSnooze,
        )
    }
}

@Composable
private fun LedgerCardBody(
    subscription: SubscriptionRecord,
    baseCurrencyCode: String,
    rates: Map<String, FxRateEntry>,
    inflationPercentBadge: Double?,
    onOpenDetail: () -> Unit,
    onMarkPaid: () -> Unit,
    onSnooze: () -> Unit,
) {
    val accents = LocalSubRadarAccents.current
    val today = LocalDate.now()
    val daysUntil = RecurrenceEngine.daysUntilDue(subscription, today)
    val isTrial = subscription.status == SubscriptionStatus.FREE_TRIAL
    val isUrgent = isTrial && daysUntil <= 7L
    val nativeMoney = CurrencyNormalizer.formatMoney(subscription.amount, subscription.currencyCode, rates)
    val monthlyBase = BurnRateAnalyzer.monthlyBaseAmount(subscription, baseCurrencyCode, rates)
    val baseMonthlyFormatted = CurrencyNormalizer.formatMoney(monthlyBase, baseCurrencyCode, rates)

    SwissLedgerCard(
        borderColor = if (isUrgent) accents.vermilion else accents.hairline,
        onClick = onOpenDetail,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                    Modifier
                        .width(4.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(subscription.category.accentHex)),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subscription.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildDueSubtitle(subscription, daysUntil),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = if (isUrgent) accents.vermilion else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$nativeMoney${stringResource(subscription.billingCycle.shortLabelRes)}",
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (subscription.currencyCode != baseCurrencyCode ||
                        subscription.billingCycle != BillingCycle.MONTHLY
                    ) {
                        Text(
                            text = stringResource(R.string.approx_monthly_base, baseMonthlyFormatted),
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LedgerCardFooterRow(
                subscription = subscription,
                daysUntil = daysUntil,
                isTrial = isTrial,
                inflationPercentBadge = inflationPercentBadge,
                onMarkPaid = onMarkPaid,
                onSnooze = onSnooze,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LedgerCardFooterRow(
    subscription: SubscriptionRecord,
    daysUntil: Long,
    isTrial: Boolean,
    inflationPercentBadge: Double?,
    onMarkPaid: () -> Unit,
    onSnooze: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LedgerCardStatusPills(
            subscription = subscription,
            daysUntil = daysUntil,
            isTrial = isTrial,
            inflationPercentBadge = inflationPercentBadge,
        )
        if (subscription.status == SubscriptionStatus.ACTIVE || isTrial) {
            LedgerCardFooterActions(
                subscriptionId = subscription.id,
                onMarkPaid = onMarkPaid,
                onSnooze = onSnooze,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LedgerCardStatusPills(
    subscription: SubscriptionRecord,
    daysUntil: Long,
    isTrial: Boolean,
    inflationPercentBadge: Double?,
) {
    val accents = LocalSubRadarAccents.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (isTrial) {
            MetricPill(
                text =
                if (daysUntil <= 0) {
                    stringResource(R.string.pill_trial_today)
                } else {
                    stringResource(R.string.pill_trial_days_left, daysUntil.toInt())
                },
                container = accents.vermilionContainer,
                content = accents.onVermilionContainer,
            )
        } else if (subscription.status != SubscriptionStatus.ACTIVE) {
            MetricPill(
                text = stringResource(subscription.status.labelRes).uppercase(Locale.getDefault()),
                container = MaterialTheme.colorScheme.surfaceContainerHigh,
                content = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (subscription.sharedSeats > 1) {
            MetricPill(
                text = stringResource(R.string.pill_seats_count, subscription.sharedSeats),
                container = MaterialTheme.colorScheme.primaryContainer,
                content = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        if (inflationPercentBadge != null && inflationPercentBadge > 0.0) {
            MetricPill(
                text = stringResource(R.string.pill_hike_percent, inflationPercentBadge.toInt()),
                container = accents.amberContainer,
                content = accents.onAmberContainer,
            )
        }
    }
}

@Composable
private fun LedgerCardFooterActions(subscriptionId: String, onMarkPaid: () -> Unit, onSnooze: () -> Unit) {
    val accents = LocalSubRadarAccents.current
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        TextButton(
            onClick = onSnooze,
            modifier = Modifier.testTag("btn_snooze_$subscriptionId"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = stringResource(R.string.cd_snooze_24h),
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                stringResource(R.string.action_snooze),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
        TextButton(
            onClick = onMarkPaid,
            modifier = Modifier.testTag("btn_paid_$subscriptionId"),
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = stringResource(R.string.cd_log_payment),
                tint = accents.mint,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                stringResource(R.string.action_paid),
                color = accents.mint,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun MetricPill(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = container,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun UrgentTrialAlertStrip(
    trialCount: Int,
    firstTrialName: String,
    daysLeft: Long,
    onOpenTrial: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = LocalSubRadarAccents.current
    SwissLedgerCard(
        modifier = modifier.fillMaxWidth().testTag("urgent_trial_banner"),
        borderColor = accents.vermilion,
        containerColor = accents.vermilionContainer.copy(alpha = 0.5f),
        onClick = onOpenTrial,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = stringResource(R.string.cd_urgent_trial),
                tint = accents.vermilion,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                val titleRes =
                    if (trialCount == 1) {
                        R.string.urgent_trial_banner_title
                    } else {
                        R.string.urgent_trial_banner_title_plural
                    }
                Text(
                    text = stringResource(titleRes, trialCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = accents.onVermilionContainer,
                )
                Text(
                    text =
                    stringResource(
                        R.string.urgent_trial_banner_body,
                        firstTrialName,
                        daysLeft.coerceAtLeast(0).toInt(),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun buildDueSubtitle(subscription: SubscriptionRecord, daysUntil: Long): String {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val formatter = DateTimeFormatter.ofPattern("MMM d", locale)
    val dueDate = RecurrenceEngine.effectiveDueDate(subscription).format(formatter)
    val countdown =
        when {
            subscription.status == SubscriptionStatus.PAUSED -> stringResource(R.string.status_paused)
            subscription.status == SubscriptionStatus.CANCELLED -> stringResource(R.string.status_cancelled)
            daysUntil < 0L -> stringResource(R.string.due_overdue, (-daysUntil).toInt(), dueDate)
            daysUntil == 0L -> stringResource(R.string.due_today, dueDate)
            daysUntil == 1L -> stringResource(R.string.due_tomorrow, dueDate)
            else -> stringResource(R.string.due_in_days, daysUntil.toInt(), dueDate)
        }
    return stringResource(
        R.string.subtitle_category_countdown,
        stringResource(subscription.category.labelRes),
        countdown,
    )
}
