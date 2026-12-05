package app.ritm.habits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.ritm.habits.R
import app.ritm.habits.domain.Habit
import app.ritm.habits.domain.HabitsData
import app.ritm.habits.domain.Stats
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * All activities together, as counts only (no goals, no percentages): this week and month,
 * the last weeks as a heatmap and as bars, and how often each activity was done.
 */
@Composable
fun StatsScreen(data: HabitsData, today: LocalDate, onOpen: (Habit) -> Unit, contentPadding: PaddingValues) {
    val monday = Stats.weekStart(today)
    val monthStart = today.withDayOfMonth(1)
    val primary = MaterialTheme.colorScheme.primary

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text(stringResource(R.string.stats), style = MaterialTheme.typography.displaySmall) }
        if (data.habits.isEmpty()) {
            item {
                EmptyMessage("📊", stringResource(R.string.stats_empty_title), stringResource(R.string.stats_empty_text), Modifier.fillMaxWidth())
            }
            return@LazyColumn
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(Stats.checksBetween(data, monday, today).toString(), stringResource(R.string.this_week), Modifier.weight(1f))
                StatTile(Stats.checksBetween(data, monthStart, today).toString(), stringResource(R.string.this_month), Modifier.weight(1f))
                StatTile(Stats.activeDays(data, monthStart, today).toString(), stringResource(R.string.active_days), Modifier.weight(1f))
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(stringResource(R.string.all_habits_heatmap), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Heatmap(weeks = 17, today = today, color = primary, score = { Stats.dayFullness(data, it) })
                }
            }
        }
        item { WeeklyBars(data, monday, today) }
        item { SectionTitle(stringResource(R.string.per_habit)) }
        val maxMonth = data.habits.maxOf { Stats.forHabit(it, data, today).thisMonth }.coerceAtLeast(1)
        items(data.habits, key = { it.id }) { habit ->
            val stats = Stats.forHabit(habit, data, today)
            val color = habitColor(habit.color)
            Card(Modifier.fillMaxWidth(), onClick = { onOpen(habit) }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    EmojiBadge(habit.emoji, color, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                habit.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(monthCountText(stats.thisMonth), style = MaterialTheme.typography.labelMedium, color = color)
                        }
                        Spacer(Modifier.height(6.dp))
                        // Relative to the most frequent activity this month, not to a goal.
                        RateBar(stats.thisMonth.toFloat() / maxMonth, color, Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(R.string.last_time_value, lastDoneText(stats.lastDone, today)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** The last 8 weeks: one bar per week, how many check-offs it had. */
@Composable
private fun WeeklyBars(data: HabitsData, monday: LocalDate, today: LocalDate) {
    val locale = currentLocale()
    val format = DateTimeFormatter.ofPattern("d MMM", locale)
    val weeks = (7 downTo 0).map { monday.minusWeeks(it.toLong()) }
    val counts = weeks.map { Stats.checksBetween(data, it, minOf(it.plusDays(6), today)) }
    val max = counts.max().coerceAtLeast(1)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(stringResource(R.string.weekly_progress), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                weeks.forEachIndexed { i, start ->
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Text(counts[i].toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.04f + 0.80f * counts[i] / max)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (start == monday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                weeks.forEach {
                    Text(
                        it.format(format),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
