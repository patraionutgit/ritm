package app.ritm.habits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.ritm.habits.R
import app.ritm.habits.domain.Habit
import app.ritm.habits.domain.HabitsData
import app.ritm.habits.domain.Stats
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters

/**
 * The main screen: the selected day's habits to check off. The week strip on top
 * lets you pick an earlier day of this week, to fill in a day you forgot.
 */
@Composable
fun TodayScreen(
    data: HabitsData,
    today: LocalDate,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    onToggle: (Habit, LocalDate) -> Unit,
    onOpen: (Habit) -> Unit,
    onAdd: () -> Unit,
    contentPadding: PaddingValues,
) {
    val due = Stats.dueOn(data, selected)
    val other = data.habits.filter { it !in due && !selected.isBefore(it.created) }
    val doneCount = due.count { data.isDone(it.id, selected) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Header(today, selected) }
        item { WeekStrip(data, today, selected, onSelect) }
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
        item { ProgressCard(doneCount, due.size, selected == today) }
        if (due.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.nothing_due),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }
        items(due, key = { it.id }) { habit ->
            HabitRow(habit, data, today, selected, onToggle, onOpen, dimmed = false)
        }
        if (other.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.not_scheduled_section)) }
            items(other, key = { "other-" + it.id }) { habit ->
                HabitRow(habit, data, today, selected, onToggle, onOpen, dimmed = true)
            }
        }
    }
}

@Composable
private fun Header(today: LocalDate, selected: LocalDate) {
    val locale = currentLocale()
    val title = when (selected) {
        today -> stringResource(R.string.today)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> selected.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) }
    }
    val subtitle = selected.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)).replaceFirstChar { it.titlecase(locale) }
    Column(Modifier.padding(bottom = 6.dp)) {
        Text(subtitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(title, style = MaterialTheme.typography.displaySmall)
    }
}

/** Monday to Sunday of the current week; each day shows how much of it was done. */
@Composable
private fun WeekStrip(data: HabitsData, today: LocalDate, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val letters = weekdayLetters()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0 until 7) {
            val date = monday.plusDays(i.toLong())
            val future = date.isAfter(today)
            val isSelected = date == selected
            val score = Stats.dayScore(data, date)
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable(enabled = !future) { onSelect(date) }
                    .padding(vertical = 10.dp)
                    .alpha(if (future) 0.4f else 1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val onColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                Text(letters[i], style = MaterialTheme.typography.labelSmall, color = onColor.copy(alpha = 0.7f))
                Spacer(Modifier.height(4.dp))
                Box(contentAlignment = Alignment.Center) {
                    ProgressRing(
                        progress = if (future) 0f else score ?: 0f,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp),
                        stroke = 3.dp,
                    )
                    Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.labelLarge, color = onColor)
                }
            }
        }
    }
}

@Composable
private fun ProgressCard(done: Int, total: Int, isToday: Boolean) {
    if (total == 0) return
    val progress = done.toFloat() / total
    Card(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                ProgressRing(progress, MaterialTheme.colorScheme.primary, Modifier.size(64.dp), stroke = 8.dp)
                Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(stringResource(R.string.done_of_total, done, total), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(
                        when {
                            done == total -> R.string.motivation_all_done
                            done == 0 && isToday -> R.string.motivation_start
                            progress >= 0.5f -> R.string.motivation_almost
                            else -> R.string.motivation_keep_going
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HabitRow(
    habit: Habit,
    data: HabitsData,
    today: LocalDate,
    selected: LocalDate,
    onToggle: (Habit, LocalDate) -> Unit,
    onOpen: (Habit) -> Unit,
    dimmed: Boolean,
) {
    val color = habitColor(habit.color)
    val done = data.isDone(habit.id, selected)
    val streak = Stats.currentStreak(habit, data.doneDates(habit.id), today)
    Card(Modifier.fillMaxWidth().alpha(if (dimmed && !done) 0.6f else 1f), onClick = { onOpen(habit) }) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(habit.emoji, color)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(habit.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (streak > 0) {
                        Text(
                            "🔥 " + pluralStringResource(R.plurals.streak_days, streak, streak),
                            style = MaterialTheme.typography.labelMedium,
                            color = color,
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    LastDays(habit, data, selected, color)
                }
            }
            Spacer(Modifier.width(10.dp))
            CheckButton(done, color, onClick = { onToggle(habit, selected) })
        }
    }
}

/** The 7 days ending on [selected]: small dots, filled when done. */
@Composable
private fun LastDays(habit: Habit, data: HabitsData, selected: LocalDate, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        for (i in 6 downTo 0) {
            val day = selected.minusDays(i.toLong())
            val done = data.isDone(habit.id, day)
            val due = habit.isScheduledOn(day) && !day.isBefore(habit.created)
            Box(
                Modifier
                    .size(7.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .then(
                        when {
                            done -> Modifier.background(color)
                            due -> Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(2.dp))
                            else -> Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        },
                    ),
            )
        }
    }
}
