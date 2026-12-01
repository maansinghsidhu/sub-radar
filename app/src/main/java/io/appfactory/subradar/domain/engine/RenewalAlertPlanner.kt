package io.appfactory.subradar.domain.engine

import io.appfactory.subradar.domain.model.AlertTrigger
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import java.time.LocalDate

/**
 * Evaluates which subscriptions require pre-renewal or free-trial conversion alerts on [today].
 */
object RenewalAlertPlanner {
    fun dueAlerts(
        subscriptions: List<SubscriptionRecord>,
        today: LocalDate,
        notificationsEnabled: Boolean,
    ): List<AlertTrigger> {
        if (!notificationsEnabled) return emptyList()

        return subscriptions
            .asSequence()
            .filter {
                it.status == SubscriptionStatus.ACTIVE || it.status == SubscriptionStatus.FREE_TRIAL
            }
            .mapNotNull { sub ->
                val dueDate = RecurrenceEngine.effectiveDueDate(sub)
                val daysUntil = RecurrenceEngine.daysUntilDue(sub, today)
                val leadDays = sub.reminderDaysBefore.coerceAtLeast(0).toLong()
                if (daysUntil in 0L..leadDays) {
                    AlertTrigger(
                        subscriptionId = sub.id,
                        subscriptionName = sub.name,
                        dueEpochDay = dueDate.toEpochDay(),
                        daysUntilDue = daysUntil.toInt(),
                        amount = sub.amount,
                        currencyCode = sub.currencyCode,
                        isTrialAlert = sub.status == SubscriptionStatus.FREE_TRIAL,
                        cancellationChecklist = sub.cancellationChecklist,
                    )
                } else {
                    null
                }
            }
            .sortedWith(compareBy<AlertTrigger> { it.daysUntilDue }.thenByDescending { it.isTrialAlert })
            .toList()
    }
}
