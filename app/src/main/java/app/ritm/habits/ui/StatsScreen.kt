package app.ritm.habits.ui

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
import androidx.compose.foundation.background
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
import java.time.temporal.TemporalAdjusters

/** All habits together: this week, the last weeks as a heatmap and as bars, and each habit's numbers. */
@Composable
fun StatsScreen(data: HabitsData, today: LocalDate, onOpen: (Habit) -> Unit, contentPadding: PaddingValues) {
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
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
            val week = periodRate(data, monday, today, today)
            val last30 = periodRate(data, today.minusDays(29), today, today)
            val best = data.habits.maxOf { Stats.currentStreak(it, data.doneDates(it.id), today) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(week.percent(), stringResource(R.string.this_week), Modifier.weight(1f))
                StatTile(last30.percent(), stringResource(R.string.last_30_days), Modifier.weight(1f))
                StatTile("🔥 $best", stringResource(R.string.top_streak), Modifier.weight(1f))
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(stringResource(R.string.all_habits_heatmap), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Heatmap(weeks = 17, today = today, color = primary, score = { Stats.dayScore(data, it) })
                }
            }
        }
        item { WeeklyBars(data, monday, today) }
        item { SectionTitle(stringResource(R.string.per_habit)) }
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
                            Text(
                                stats.rate30?.let { "${(it * 100).toInt()}%" } ?: "–",
                                style = MaterialTheme.typography.labelLarge,
                                color = color,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        RateBar(stats.rate30 ?: 0f, color, Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(R.string.streak_summary, stats.currentStreak, stats.bestStreak),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** The last 8 weeks: one bar per week, the share of due habits done. */
@Composable
private fun WeeklyBars(data: HabitsData, monday: LocalDate, today: LocalDate) {
    val locale = currentLocale()
    val format = DateTimeFormatter.ofPattern("d MMM", locale)
    val weeks = (7 downTo 0).map { monday.minusWeeks(it.toLong()) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(stringResource(R.string.weekly_progress), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                weeks.forEach { start ->
                    val rate = periodRate(data, start, minOf(start.plusDays(6), today), today)
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Text(rate.percent(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.04f + 0.80f * (rate ?: 0f))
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
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Done / due over [from]..[to]; today counts only for the habits already done. Null = nothing due. */
private fun periodRate(data: HabitsData, from: LocalDate, to: LocalDate, today: LocalDate): Float? {
    var due = 0
    var done = 0
    var day = from
    while (!day.isAfter(to)) {
        Stats.dueOn(data, day).forEach {
            val isDone = data.isDone(it.id, day)
            if (day != today || isDone) {
                due++
                if (isDone) done++
            }
        }
        day = day.plusDays(1)
    }
    return if (due == 0) null else done.toFloat() / due
}

private fun Float?.percent(): String = this?.let { "${(it * 100).toInt()}%" } ?: "–"
