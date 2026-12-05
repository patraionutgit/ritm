package app.ritm.habits.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.ritm.habits.R
import app.ritm.habits.domain.Habit
import app.ritm.habits.domain.HabitsData
import app.ritm.habits.domain.Stats
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle

/** One habit: its numbers, a month calendar to fill in or correct, and the last weeks at a glance. */
@Composable
fun DetailScreen(
    habit: Habit,
    data: HabitsData,
    today: LocalDate,
    onToggle: (LocalDate) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
) {
    val color = habitColor(habit.color)
    val done = data.doneDates(habit.id)
    val stats = Stats.forHabit(habit, data, today)
    var monthText by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val month = YearMonth.parse(monthText)
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val firstMonth = YearMonth.from(minOf(habit.created, done.minOrNull() ?: habit.created))

    Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onEdit) { Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.edit_habit)) }
            IconButton(onClick = { confirmDelete = true }) { Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.delete)) }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = contentPadding.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiBadge(habit.emoji, color, size = 64.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(habit.name, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        scheduleText(habit) + (habit.reminder?.let { "  ·  🔔 $it" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    "🔥 ${stats.currentStreak}",
                    pluralStringResource(R.plurals.current_streak_label, stats.currentStreak),
                    Modifier.weight(1f),
                    color,
                )
                StatTile("🏆 ${stats.bestStreak}", stringResource(R.string.best_streak), Modifier.weight(1f), color)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(stats.totalDone.toString(), stringResource(R.string.total_done), Modifier.weight(1f), color)
                StatTile(
                    stats.rate30?.let { "${(it * 100).toInt()}%" } ?: "–",
                    stringResource(R.string.rate_30_days),
                    Modifier.weight(1f),
                    color,
                )
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 12.dp)) {
                    MonthCalendar(
                        month = month,
                        today = today,
                        color = color,
                        isDone = { it in done },
                        isScheduled = { habit.isScheduledOn(it) && !it.isBefore(habit.created) },
                        onToggle = onToggle,
                        onMonthChange = { monthText = it.toString() },
                        canGoBack = month > firstMonth,
                    )
                    Text(
                        stringResource(R.string.calendar_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, end = 8.dp),
                    )
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(stringResource(R.string.last_weeks), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Heatmap(weeks = 17, today = today, color = color, score = { date ->
                        when {
                            date in done -> 1f
                            date.isBefore(habit.created) || !habit.isScheduledOn(date) -> null
                            else -> 0f
                        }
                    })
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_title, habit.name)) },
            text = { Text(stringResource(R.string.delete_text)) },
            confirmButton = {
                TextButton({
                    confirmDelete = false
                    onDelete()
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** "Every day", "Weekdays", "Weekend" or the short day names ("Mon, Wed, Fri"). */
@Composable
fun scheduleText(habit: Habit): String {
    val locale = currentLocale()
    return when (habit.days) {
        Habit.ALL_DAYS -> stringResource(R.string.every_day)
        setOf(1, 2, 3, 4, 5) -> stringResource(R.string.weekdays)
        setOf(6, 7) -> stringResource(R.string.weekend)
        else -> habit.days.sorted().joinToString(", ") { DayOfWeek.of(it).getDisplayName(TextStyle.SHORT, locale) }
    }
}
