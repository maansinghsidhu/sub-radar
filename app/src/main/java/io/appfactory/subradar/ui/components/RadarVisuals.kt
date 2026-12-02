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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.subradar.domain.engine.BurnRateAnalyzer
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.engine.RecurrenceEngine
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

private val DAY_MONTH_FORMATTER = DateTimeFormatter.ofPattern("MMM d", Locale.US)
private val WEEKDAY_SHORT_FORMATTER = DateTimeFormatter.ofPattern("EEE", Locale.US)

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
    val periodSuffix = if (showAnnual) "/yr" else "/mo"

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
                    text = "${summary.activePaidCount} active paid",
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
                        text = "${summary.activeTrialCount} trials (+$trialDelta/mo pending)",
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
            text = if (showAnnual) "ANNUALIZED COMMITMENT" else "MONTHLY BURN LEDGER",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
        )
        Surface(
            modifier =
            Modifier
                .testTag("toggle_burn_period")
                .clickable(onClick = onTogglePeriod),
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Text(
                text = if (showAnnual) "ANNUAL · SWITCH" else "MONTHLY · SWITCH",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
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
                    text = "${cat.category.label.substringBefore(" &")} ${cat.sharePercent.toInt()}%",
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
        var xCursor = 0f
        categories.forEach { cat ->
            val segWidth = ((cat.monthlyNormalized / total).toFloat() * usableWidth).coerceAtLeast(4f)
            drawRoundRect(
                color = Color(cat.category.accentHex),
                topLeft = Offset(xCursor, 0f),
                size = Size(segWidth, size.height),
                cornerRadius = CornerRadius(6f, 6f),
            )
            xCursor += segWidth + gapPx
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
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "30-DAY RENEWAL STRIP",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (selectedEpochDay != null) {
                val dateLabel = LocalDate.ofEpochDay(selectedEpochDay).format(DAY_MONTH_FORMATTER)
                Text(
                    text = "FILTERED: $dateLabel (CLEAR)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onSelectDay(selectedEpochDay) },
                )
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

@Composable
private fun CalendarDayTile(
    index: Int,
    bucket: DailyRenewalBucket,
    isSelected: Boolean,
    accents: io.appfactory.subradar.ui.theme.SubRadarAccents,
    onClick: () -> Unit,
) {
    val date = LocalDate.ofEpochDay(bucket.epochDay)
    val hasItems = bucket.items.isNotEmpty()
    val borderColor =
        when {
            isSelected -> MaterialTheme.colorScheme.primary
            bucket.hasTrialExpiry -> accents.vermilion
            hasItems -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else -> accents.hairline
        }
    val bgColor =
        when {
            isSelected -> MaterialTheme.colorScheme.primaryContainer
            bucket.hasTrialExpiry -> accents.vermilionContainer.copy(alpha = 0.4f)
            else -> accents.elevatedCard
        }

    Surface(
        modifier =
        Modifier
            .width(58.dp)
            .testTag("calendar_day_$index")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.small,
        color = bgColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (index == 0) "TODAY" else date.format(WEEKDAY_SHORT_FORMATTER).uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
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
                    .background(
                        when {
                            bucket.hasTrialExpiry -> accents.vermilion
                            hasItems -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ),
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
            val bgColor by animateColorAsState(
                targetValue =
                if (dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd) {
                    accents.mint
                } else {
                    accents.mintContainer
                },
                label = "swipe_mint_bg",
            )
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
                        contentDescription = "Mark Paid",
                        tint = Color.White,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SWIPE TO LOG PAYMENT",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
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
                        text = "$nativeMoney${subscription.billingCycle.shortLabel}",
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (subscription.currencyCode != baseCurrencyCode ||
                        subscription.billingCycle != io.appfactory.subradar.domain.model.BillingCycle.MONTHLY
                    ) {
                        Text(
                            text = "≈ $baseMonthlyFormatted/mo",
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
    val accents = LocalSubRadarAccents.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (isTrial) {
                MetricPill(
                    text = if (daysUntil <= 0) "TRIAL TODAY" else "TRIAL · ${daysUntil}D LEFT",
                    container = accents.vermilionContainer,
                    content = accents.onVermilionContainer,
                )
            } else if (subscription.status != SubscriptionStatus.ACTIVE) {
                MetricPill(
                    text = subscription.status.label.uppercase(Locale.US),
                    container = MaterialTheme.colorScheme.surfaceContainerHigh,
                    content = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (subscription.sharedSeats > 1) {
                MetricPill(
                    text = "${subscription.sharedSeats} SEATS",
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            if (inflationPercentBadge != null && inflationPercentBadge > 0.0) {
                MetricPill(
                    text = "+${inflationPercentBadge.toInt()}% HIKE",
                    container = accents.amberContainer,
                    content = accents.onAmberContainer,
                )
            }
        }

        if (subscription.status == SubscriptionStatus.ACTIVE || isTrial) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(
                    onClick = onSnooze,
                    modifier = Modifier.testTag("btn_snooze_${subscription.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = "Snooze 24 hours",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Snooze", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                TextButton(
                    onClick = onMarkPaid,
                    modifier = Modifier.testTag("btn_paid_${subscription.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Log Payment",
                        tint = accents.mint,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Paid", color = accents.mint, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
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
                contentDescription = "Urgent free trial expiration",
                tint = accents.vermilion,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$trialCount TRIAL EXPIRING SOON",
                    style = MaterialTheme.typography.labelMedium,
                    color = accents.onVermilionContainer,
                )
                Text(
                    text = "$firstTrialName converts in ${daysLeft.coerceAtLeast(0)}d — tap for cancel checklist",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

private fun buildDueSubtitle(subscription: SubscriptionRecord, daysUntil: Long): String {
    val dueDate = RecurrenceEngine.effectiveDueDate(subscription).format(DAY_MONTH_FORMATTER)
    val countdown =
        when {
            subscription.status == SubscriptionStatus.PAUSED -> "Paused"
            subscription.status == SubscriptionStatus.CANCELLED -> "Cancelled"
            daysUntil < 0L -> "Overdue ${-daysUntil}d ($dueDate)"
            daysUntil == 0L -> "Due today ($dueDate)"
            daysUntil == 1L -> "Due tomorrow ($dueDate)"
            else -> "Due in ${daysUntil}d ($dueDate)"
        }
    return "${subscription.category.label} · $countdown"
}
