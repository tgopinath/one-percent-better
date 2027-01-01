package com.onepercent.app.widget

import com.baniantree.lang.tr
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import com.baniantree.lang.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import com.baniantree.lang.widget.Text
import androidx.glance.text.TextAlign
import com.onepercent.app.MainActivity
import com.onepercent.app.R
import com.onepercent.app.data.repo.HabitRepository
import com.onepercent.app.ui.components.CompletionCheck
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.OpTopBar
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import com.onepercent.domain.model.HabitStatus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Small single-habit widget: one big tap-to-complete button and the habit's current streak. */
class HabitWidget : GlanceAppWidget() {
    companion object {
        val HABIT_KEY = stringPreferencesKey("habit_id")
        private val TINY = DpSize(90.dp, 90.dp)
        private val SMALL = DpSize(110.dp, 110.dp)
        private val WIDE = DpSize(200.dp, 110.dp)
    }

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(setOf(TINY, SMALL, WIDE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val habitId = getAppWidgetState<Preferences>(context, PreferencesGlanceStateDefinition, id)[HABIT_KEY]
        val model = habitId?.let { hid -> runCatching { WidgetModels.habit(context.widgetDeps().growth().snapshot.first(), hid) }.getOrNull() }
        provideContent { HabitContent(habitId, model) }
    }
}

class HabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HabitWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdater.scheduleMidnight(context, context.widgetDeps().time())
    }
}

@Composable
private fun HabitContent(habitId: String?, m: SingleHabitModel?) {
    val size = LocalSize.current
    val wide = size.width >= 200.dp
    val buttonSize = if (size.height < 110.dp) 44.dp else 56.dp
    Box(
        GlanceModifier.fillMaxSize().appWidgetBackground().background(ImageProvider(R.drawable.widget_background)).padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (m == null) {
            // Not configured yet, or the habit was deleted.
            Column(
                GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>(actionParametersOf(WidgetKeys.target to "home"))),
                horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically,
            ) {
                WIcon(R.drawable.ic_widget_add, WColors.primary, 28.dp)
                Text(
                    if (habitId == null) "Pick a habit" else "Habit removed",
                    style = wText(12.sp, WColors.textSecondary, FontWeight.Medium).copy(textAlign = TextAlign.Center),
                )
            }
            return@Box
        }
        val done = m.state == SingleHabitState.DONE
        val toggle = if (m.canToggle) GlanceModifier.clickable(actionRunCallback<ToggleHabitAction>(actionParametersOf(WidgetKeys.habitId to m.id))) else GlanceModifier
        val button = @Composable {
            Box(
                toggle.semantics { contentDescription = tr(if (done) "${m.title}, done today. Tap to undo." else "Mark ${m.title} done") },
                contentAlignment = Alignment.Center,
            ) {
                WIcon(
                    if (done) R.drawable.ic_widget_check else R.drawable.ic_widget_circle,
                    if (done) WColors.habit(m.color) else if (m.canToggle) WColors.habit(m.color) else WColors.outline,
                    buttonSize,
                )
            }
        }
        val info = @Composable {
            Column(horizontalAlignment = if (wide) Alignment.Start else Alignment.CenterHorizontally) {
                Text(
                    m.title, maxLines = if (wide) 2 else 1,
                    style = wText(14.sp, weight = FontWeight.Bold).copy(textAlign = if (wide) TextAlign.Start else TextAlign.Center),
                    modifier = GlanceModifier.clickable(actionStartActivity<MainActivity>(actionParametersOf(WidgetKeys.target to "habit:${m.id}"))),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WIcon(R.drawable.ic_widget_flame, if (m.streak > 0) WColors.flame else WColors.outline, 13.dp)
                    Spacer(GlanceModifier.width(3.dp))
                    Text(
                        when {
                            m.weekly -> "${m.streak}-week streak"
                            else -> "${m.streak}-day streak"
                        },
                        style = CaptionStyle, maxLines = 1,
                    )
                }
                val status = when (m.state) {
                    SingleHabitState.DONE -> "Done today"
                    SingleHabitState.DUE -> if (m.shielded) "Shielded today" else "Due today"
                    SingleHabitState.NOT_DUE -> "Not due today"
                    SingleHabitState.PAUSED -> "Paused"
                    SingleHabitState.ARCHIVED -> "Archived"
                }
                if (wide || size.height >= 140.dp) Text(
                    "$status · ${m.strength}% strong", maxLines = 1,
                    style = wText(11.sp, if (done) WColors.success else if (m.shielded) WColors.shield else WColors.textSecondary, FontWeight.Medium),
                )
            }
        }
        if (wide) {
            Row(GlanceModifier.fillMaxSize().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                button()
                Spacer(GlanceModifier.width(12.dp))
                info()
            }
        } else {
            Column(GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
                button()
                Spacer(GlanceModifier.height(6.dp))
                info()
            }
        }
    }
}

/** Opens when the single-habit widget is placed (or reconfigured): pick which habit it shows. */
@AndroidEntryPoint
class HabitWidgetConfigActivity : ComponentActivity() {
    @Inject lateinit var habits: HabitRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Backing out leaves no half-configured widget.
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        enableEdgeToEdge()
        val active = habits.habits.map { list -> list.filter { it.status == HabitStatus.ACTIVE } }
        setContent {
            OnePercentTheme {
                val list by active.collectAsState(initial = null)
                val scope = rememberCoroutineScope()
                Scaffold(topBar = { OpTopBar("Choose a habit") }, containerColor = MaterialTheme.colorScheme.background) { pad ->
                    LazyColumn(
                        Modifier.padding(pad),
                        contentPadding = PaddingValues(Spacing.gutter),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        val items = list
                        if (items != null && items.isEmpty()) item {
                            Text("Add a habit in the app first, then place this widget again.", style = MaterialTheme.typography.bodyLarge, color = OnePercentTheme.colors.textSecondary)
                        }
                        items(items.orEmpty(), key = { it.id }) { h ->
                            OpCard(Modifier.fillMaxWidth(), onClick = { scope.launch { choose(appWidgetId, h.id) } }, padding = PaddingValues(Spacing.md)) {
                                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Text(h.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    CompletionCheck(false, androidx.compose.ui.graphics.Color(h.color), false, h.title) {}
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun choose(appWidgetId: Int, habitId: String) {
        val glanceId = GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId)
        updateAppWidgetState(this, glanceId) { it[HabitWidget.HABIT_KEY] = habitId }
        HabitWidget().update(this, glanceId)
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        finish()
    }
}
