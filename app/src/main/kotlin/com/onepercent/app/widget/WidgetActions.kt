package com.onepercent.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.onepercent.app.data.notifications.NotificationHelper

object WidgetKeys {
    val habitId = ActionParameters.Key<String>("habitId")
    /** Same extra name MainActivity reads for notification taps, so widgets deep-link the same way. */
    val target = ActionParameters.Key<String>(NotificationHelper.EXTRA_TARGET)
}

/**
 * Check-off from a widget. Goes through HabitRepository.toggle, the exact path the app's own
 * check button uses: the completion row is keyed habitId_date (idempotent), the XP award is a
 * ledger row with a unique key, and GrowthEngine re-checks perfect day, milestones and
 * achievements. A widget can't award anything the app couldn't, and the server re-derives XP from
 * the synced completion record anyway.
 */
class ToggleHabitAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[WidgetKeys.habitId] ?: return
        val deps = context.widgetDeps()
        runCatching { deps.habits().toggle(id, deps.time().today()) }
        WidgetUpdater.refreshAll(context)
    }
}
