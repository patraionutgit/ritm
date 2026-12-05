package app.ritm.habits.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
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
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.ritm.habits.MainActivity
import app.ritm.habits.R
import app.ritm.habits.domain.Habit
import app.ritm.habits.domain.HabitsData
import app.ritm.habits.domain.Stats
import app.ritm.habits.store
import java.time.LocalDate

/**
 * The home screen widget: today's habits, each with a check circle that toggles it
 * without opening the app. Colors follow the system (Material You on Android 12+).
 */
class HabitsWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val title = context.getString(R.string.today)
        val empty = context.getString(R.string.widget_empty)
        provideContent {
            // While the widget's session is alive, provideGlance is not called again: an update
            // only recomposes. So the data must be observed here, not read once above.
            val data by context.store.data.collectAsState()
            GlanceTheme { Content(data, LocalDate.now(), title, empty) }
        }
    }

    @Composable
    private fun Content(data: HabitsData, today: LocalDate, title: String, empty: String) {
        val due = Stats.dueOn(data, today)
        val done = due.count { data.isDone(it.id, today) }
        Column(
            GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .cornerRadius(24.dp)
                .background(GlanceTheme.colors.widgetBackground)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                GlanceModifier.fillMaxWidth().clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface),
                    modifier = GlanceModifier.defaultWeight(),
                )
                if (due.isNotEmpty()) {
                    Text(
                        "$done/${due.size}",
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.primary),
                    )
                }
            }
            Spacer(GlanceModifier.height(8.dp))
            when {
                due.isEmpty() -> Message(empty)
                else -> LazyColumn(GlanceModifier.fillMaxSize()) {
                    items(due, itemId = { it.id.hashCode().toLong() }) { habit ->
                        HabitItem(habit, data.isDone(habit.id, today))
                    }
                }
            }
        }
    }

    @Composable
    private fun Message(text: String) {
        Box(GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>()), contentAlignment = Alignment.Center) {
            Text(text, style = TextStyle(fontSize = 14.sp, color = GlanceTheme.colors.onSurfaceVariant))
        }
    }

    @Composable
    private fun HabitItem(habit: Habit, done: Boolean) {
        Column {
            Row(
                GlanceModifier
                    .fillMaxWidth()
                    .cornerRadius(14.dp)
                    .background(GlanceTheme.colors.secondaryContainer)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .clickable(actionRunCallback<ToggleHabitAction>(actionParametersOf(HabitKey to habit.id))),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(habit.emoji, style = TextStyle(fontSize = 18.sp))
                Spacer(GlanceModifier.width(10.dp))
                Text(
                    habit.name,
                    maxLines = 1,
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.onSecondaryContainer),
                    modifier = GlanceModifier.defaultWeight(),
                )
                Image(
                    ImageProvider(if (done) R.drawable.ic_check_circle else R.drawable.ic_circle_outline),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(if (done) GlanceTheme.colors.primary else GlanceTheme.colors.outline),
                    modifier = GlanceModifier.size(26.dp),
                )
            }
            Spacer(GlanceModifier.height(6.dp))
        }
    }
}

private val HabitKey = ActionParameters.Key<String>("habit")

/** A tap on a habit in the widget: toggles today. The store redraws the widget after the change. */
class ToggleHabitAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[HabitKey] ?: return
        context.store.toggle(id, LocalDate.now())
    }
}

class HabitsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HabitsWidget()
}
