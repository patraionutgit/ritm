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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.ritm.habits.R
import app.ritm.habits.domain.Habit
import app.ritm.habits.domain.HabitsData
import app.ritm.habits.domain.Stats
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * The first page, a journal: the month calendar (dots = what was done each day), the
 * selected day's activities to check off, then each activity's last weeks at a glance.
 */
@Composable
fun HomeScreen(
    data: HabitsData,
    today: LocalDate,
    selected: LocalDate,
    month: YearMonth,
    onSelect: (LocalDate) -> Unit,
    onMonthChange: (YearMonth) -> Unit,
    onToggle: (Habit, LocalDate) -> Unit,
    onOpen: (Habit) -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { PageHeader(stringResource(R.string.app_name), onSettings, Modifier.padding(start = 4.dp)) }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 10.dp)) {
                    JournalCalendar(
                        month = month,
                        today = today,
                        selected = selected,
                        dots = { date -> Stats.doneOn(data, date).map { habitColor(it.color) } },
                        onSelect = onSelect,
                        onMonthChange = onMonthChange,
                    )
                }
            }
        }

        if (data.habits.isEmpty()) {
            item {
                EmptyMessage(
                    emoji = "🌱",
                    title = stringResource(R.string.empty_title),
                    text = stringResource(R.string.empty_text),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(onClick = onAdd) { Text(stringResource(R.string.add_first_habit)) }
                }
            }
            return@LazyColumn
        }

        item { DayTitle(today, selected) }
        items(data.habits, key = { "day-" + it.id }) { habit ->
            DayRow(habit, data.isDone(habit.id, selected), onToggle = { onToggle(habit, selected) })
        }

        item { SectionTitle(stringResource(R.string.last_weeks), Modifier.padding(horizontal = 4.dp)) }
        items(data.habits, key = { "grid-" + it.id }) { habit ->
            ActivityGrid(habit, data, today, onOpen = { onOpen(habit) })
        }
    }
}

@Composable
private fun DayTitle(today: LocalDate, selected: LocalDate) {
    val locale = currentLocale()
    val date = selected.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)).replaceFirstChar { it.titlecase(locale) }
    val title = when (selected) {
        today -> stringResource(R.string.today)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> date
    }
    Column(Modifier.padding(start = 4.dp, top = 8.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(
            if (selected == today || selected == today.minusDays(1)) date + " · " + stringResource(R.string.what_did_you_do)
            else stringResource(R.string.what_did_you_do),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DayRow(habit: Habit, done: Boolean, onToggle: () -> Unit) {
    val color = habitColor(habit.color)
    Card(Modifier.fillMaxWidth(), onClick = onToggle) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(habit.emoji, color, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                habit.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            CheckButton(done, color, onClick = onToggle, size = 38.dp)
        }
    }
}

/** One activity's card: name, how often this month, and its heatmap of the last weeks. */
@Composable
private fun ActivityGrid(habit: Habit, data: HabitsData, today: LocalDate, onOpen: () -> Unit) {
    val color = habitColor(habit.color)
    val done = data.doneDates(habit.id)
    val stats = Stats.forHabit(habit, data, today)
    Card(Modifier.fillMaxWidth(), onClick = onOpen) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiBadge(habit.emoji, color, size = 34.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(habit.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        monthCountText(stats.thisMonth),
                        style = MaterialTheme.typography.labelMedium,
                        color = color,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Heatmap(weeks = 17, today = today, color = color, score = { if (it in done) 1f else 0f })
        }
    }
}

/** "3 times this month", or "Nothing this month yet". */
@Composable
fun monthCountText(count: Int): String =
    if (count == 0) stringResource(R.string.none_this_month) else pluralStringResource(R.plurals.times_this_month, count, count)

/** "today", "yesterday", "5 days ago" or "never". */
@Composable
fun lastDoneText(lastDone: LocalDate?, today: LocalDate): String {
    if (lastDone == null) return stringResource(R.string.never)
    val days = java.time.temporal.ChronoUnit.DAYS.between(lastDone, today).toInt()
    return when (days) {
        0 -> stringResource(R.string.today).lowercase(currentLocale())
        1 -> stringResource(R.string.yesterday).lowercase(currentLocale())
        else -> pluralStringResource(R.plurals.days_ago, days, days)
    }
}
