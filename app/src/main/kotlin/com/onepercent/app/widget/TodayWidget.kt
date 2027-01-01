package com.onepercent.app.widget

import com.baniantree.lang.tr
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import com.baniantree.lang.widget.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.onepercent.app.MainActivity
import com.onepercent.app.R
import kotlinx.coroutines.flow.first
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * "Today" widget: today's habits with one-tap check-off, per-habit streak flames, the overall
 * streak and XP/level progress. Responsive: small sizes drop the list, wide sizes show more.
 */
class TodayWidget : GlanceAppWidget() {
    companion object {
        private val SMALL = DpSize(180.dp, 110.dp)
        private val MEDIUM = DpSize(250.dp, 180.dp)
        private val LARGE = DpSize(300.dp, 280.dp)
    }

    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val model = runCatching { WidgetModels.today(context.widgetDeps().growth().snapshot.first()) }.getOrNull()
        provideContent { TodayContent(model) }
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdater.scheduleMidnight(context, context.widgetDeps().time())
    }
}

/** Built on each render so a locale change is picked up. */
private val dateFmt: DateTimeFormatter get() = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())

private fun openApp(target: String) = actionStartActivity<MainActivity>(actionParametersOf(WidgetKeys.target to target))

@Composable
private fun TodayContent(m: TodayWidgetModel?) {
    val size = LocalSize.current
    Column(
        GlanceModifier.fillMaxSize().appWidgetBackground().background(ImageProvider(R.drawable.widget_background))
            .padding(WidgetPadding),
    ) {
        if (m == null) {
            Text("Open 1% Better to get started", style = BodyStyle, modifier = GlanceModifier.clickable(openApp("home")))
            return@Column
        }
        Header(m)
        Spacer(GlanceModifier.height(8.dp))
        LevelBar(m)
        if (m.shieldName != null) {
            Spacer(GlanceModifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = GlanceModifier.clickable(openApp("shields"))) {
                WIcon(R.drawable.ic_widget_shield, WColors.shield, 12.dp)
                Spacer(GlanceModifier.width(4.dp))
                Text("${m.shieldName} shield on: misses won't break streaks", style = wText(11.sp, WColors.shield, FontWeight.Medium), maxLines = 1)
            }
        }
        if (size.height >= 160.dp) {
            Spacer(GlanceModifier.height(10.dp))
            // Weight, not fillMaxSize: the list takes the space left under the header and scrolls.
            Box(GlanceModifier.defaultWeight().fillMaxWidth()) { HabitList(m) }
        }
    }
}

@Composable
private fun Header(m: TodayWidgetModel) {
    Row(GlanceModifier.fillMaxWidth().clickable(openApp("home")), verticalAlignment = Alignment.CenterVertically) {
        Column(GlanceModifier.defaultWeight()) {
            Text("Today", style = TitleStyle)
            Text(
                if (m.total == 0) m.today.format(dateFmt) else "${m.today.format(dateFmt)} · ${m.completed}/${m.total} done",
                style = CaptionStyle, maxLines = 1,
            )
        }
        // Overall 1% streak.
        Row(
            GlanceModifier.background(ImageProvider(R.drawable.widget_pill)).padding(horizontal = 10.dp, vertical = 5.dp)
                .semantics { contentDescription = tr("${m.overallStreak} day streak") },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WIcon(R.drawable.ic_widget_flame, WColors.flame, 16.dp)
            Spacer(GlanceModifier.width(4.dp))
            Text("${m.overallStreak}", style = wText(14.sp, weight = FontWeight.Bold))
        }
    }
}

@Composable
private fun LevelBar(m: TodayWidgetModel) {
    Column(GlanceModifier.fillMaxWidth().clickable(openApp("progress"))) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Lv ${m.levelNumber} · ${m.levelTitle}", style = wText(12.sp, WColors.primary, FontWeight.Bold), modifier = GlanceModifier.defaultWeight(), maxLines = 1)
            Text(
                m.nextLevelXp?.let { "${m.totalXp} / $it XP" } ?: "${m.totalXp} XP",
                style = CaptionStyle, maxLines = 1,
            )
        }
        Spacer(GlanceModifier.height(4.dp))
        LinearProgressIndicator(
            progress = m.levelProgress.coerceIn(0f, 1f),
            modifier = GlanceModifier.fillMaxWidth().height(6.dp),
            color = WColors.primary,
            backgroundColor = WColors.track,
        )
    }
}

@Composable
private fun HabitList(m: TodayWidgetModel) {
    when {
        !m.hasAnyHabits -> EmptyMessage("No habits yet", "Tap to add your first one", "home")
        m.habits.isEmpty() -> EmptyMessage("Rest day", "Nothing scheduled today", "home")
        else -> LazyColumn(GlanceModifier.fillMaxSize()) {
            if (m.allDone) item { AllDoneBanner(m) }
            items(m.habits, itemId = { it.id.hashCode().toLong() }) { h -> HabitRowItem(h) }
        }
    }
}

@Composable
private fun AllDoneBanner(m: TodayWidgetModel) {
    Column(GlanceModifier.fillMaxWidth().padding(bottom = 6.dp)) {
        Text("All done. You're 1% better today.", style = wText(12.sp, WColors.success, FontWeight.Bold), maxLines = 1)
        if (m.xpToday > 0) Text("+${m.xpToday} XP today", style = CaptionStyle)
    }
}

@Composable
private fun HabitRowItem(h: WidgetHabit) {
    Column(GlanceModifier.fillMaxWidth().padding(bottom = 6.dp)) {
        Row(
            GlanceModifier.fillMaxWidth().background(ImageProvider(R.drawable.widget_row_background)).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The whole check area is the tap target (48dp tall row) for easy one-thumb use.
            Box(
                GlanceModifier.clickable(actionRunCallback<ToggleHabitAction>(actionParametersOf(WidgetKeys.habitId to h.id)))
                    .semantics { contentDescription = tr(if (h.done) "${h.title}, done. Tap to undo." else "Mark ${h.title} done") },
                contentAlignment = Alignment.Center,
            ) {
                WIcon(if (h.done) R.drawable.ic_widget_check else R.drawable.ic_widget_circle, if (h.done) WColors.habit(h.color) else WColors.outline, 28.dp)
            }
            Spacer(GlanceModifier.width(10.dp))
            Text(
                h.title,
                style = TextStyle(color = if (h.done) WColors.textSecondary else WColors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight().clickable(openApp("habit:${h.id}")),
            )
            if (h.streak > 0) {
                Spacer(GlanceModifier.width(6.dp))
                WIcon(R.drawable.ic_widget_flame, WColors.flame, 14.dp)
                Spacer(GlanceModifier.width(2.dp))
                Text(streakLabel(h.streak, h.weekly), style = wText(12.sp, weight = FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun EmptyMessage(title: String, subtitle: String, target: String) {
    Column(GlanceModifier.fillMaxSize().clickable(openApp(target)), horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = wText(14.sp, weight = FontWeight.Bold).copy(textAlign = TextAlign.Center))
        Text(subtitle, style = CaptionStyle.copy(textAlign = TextAlign.Center))
    }
}
