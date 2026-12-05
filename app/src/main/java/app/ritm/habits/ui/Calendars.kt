package app.ritm.habits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ritm.habits.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Composable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

/** "L", "M", … — the narrow weekday names in the app language, Monday first. */
@Composable
fun weekdayLetters(): List<String> {
    val locale = currentLocale()
    return DayOfWeek.entries.map { it.getDisplayName(TextStyle.NARROW_STANDALONE, locale).uppercase(locale) }
}

/**
 * A GitHub-style grid: one column per week (Monday on top), the last [weeks] weeks up to today.
 * [score] gives 0..1 per day, or null when nothing was due.
 */
@Composable
fun Heatmap(weeks: Int, today: LocalDate, color: Color, score: (LocalDate) -> Float?, modifier: Modifier = Modifier) {
    val locale = currentLocale()
    val firstMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks((weeks - 1).toLong())
    val letters = weekdayLetters()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val labelWidth = 16.dp
        val gap = 3.dp
        val cell = (maxWidth - labelWidth - gap * weeks) / weeks
        Column {
            // Month names above the first week of each month.
            Row(Modifier.height(16.dp)) {
                Spacer(Modifier.width(labelWidth + gap))
                for (w in 0 until weeks) {
                    val monday = firstMonday.plusWeeks(w.toLong())
                    val label = (0L..6L).map { monday.plusDays(it) }.firstOrNull { it.dayOfMonth == 1 }
                        ?.month?.getDisplayName(TextStyle.SHORT_STANDALONE, locale)
                    Box(Modifier.width(cell + gap)) {
                        if (label != null) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.wrapContentWidth(Alignment.Start, unbounded = true),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            for (d in 0 until 7) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(labelWidth)) {
                        if (d % 2 == 0) {
                            Text(letters[d], fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.width(gap))
                    for (w in 0 until weeks) {
                        val date = firstMonday.plusWeeks(w.toLong()).plusDays(d.toLong())
                        Box(
                            Modifier
                                .size(cell)
                                .clip(RoundedCornerShape(cell * 0.28f))
                                .background(if (date.isAfter(today)) Color.Transparent else heatColor(score(date), color)),
                        )
                        Spacer(Modifier.width(gap))
                    }
                }
                Spacer(Modifier.height(gap))
            }
        }
    }
}

/**
 * One month of one activity: done days filled with [color], today outlined.
 * Past days and today can be toggled; future days can't.
 */
@Composable
fun MonthCalendar(
    month: YearMonth,
    today: LocalDate,
    color: Color,
    isDone: (LocalDate) -> Boolean,
    onToggle: (LocalDate) -> Unit,
    onMonthChange: (YearMonth) -> Unit,
) {
    val locale = currentLocale()
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) } +
                    " " + month.year,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onMonthChange(month.minusMonths(1)) }) {
                Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.previous_month))
            }
            IconButton(onClick = { onMonthChange(month.plusMonths(1)) }, enabled = month < YearMonth.from(today)) {
                Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.next_month))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            weekdayLetters().forEach {
                Text(
                    it,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        val first = month.atDay(1)
        val offset = first.dayOfWeek.value - 1
        val cells = offset + month.lengthOfMonth()
        val rows = (cells + 6) / 7
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (c in 0 until 7) {
                    val index = r * 7 + c - offset
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
                        if (index in 0 until month.lengthOfMonth()) {
                            val date = first.plusDays(index.toLong())
                            DayCell(date, today, color, isDone(date), onToggle)
                        }
                    }
                }
            }
        }
    }
}

/**
 * The home calendar: each day shows a colored dot per activity done (up to 4), the selected
 * day is filled, today is outlined. Tapping a day selects it; future days can't be selected.
 */
@Composable
fun JournalCalendar(
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate,
    dots: (LocalDate) -> List<Color>,
    onSelect: (LocalDate) -> Unit,
    onMonthChange: (YearMonth) -> Unit,
) {
    val locale = currentLocale()
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) } +
                    " " + month.year,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onMonthChange(month.minusMonths(1)) }) {
                Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.previous_month))
            }
            IconButton(onClick = { onMonthChange(month.plusMonths(1)) }, enabled = month < YearMonth.from(today)) {
                Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.next_month))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            weekdayLetters().forEach {
                Text(
                    it,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        val first = month.atDay(1)
        val offset = first.dayOfWeek.value - 1
        val rows = (offset + month.lengthOfMonth() + 6) / 7
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val index = r * 7 + c - offset
                    Box(Modifier.weight(1f).padding(vertical = 3.dp), contentAlignment = Alignment.Center) {
                        if (index in 0 until month.lengthOfMonth()) {
                            val date = first.plusDays(index.toLong())
                            JournalDay(date, today, date == selected, dots(date), onSelect)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalDay(date: LocalDate, today: LocalDate, selected: Boolean, dots: List<Color>, onSelect: (LocalDate) -> Unit) {
    val future = date.isAfter(today)
    val primary = MaterialTheme.colorScheme.primary
    Column(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !future) { onSelect(date) }
            .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (selected) primary else Color.Transparent)
                .then(if (date == today && !selected) Modifier.border(2.dp, primary, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected || date == today) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    selected -> MaterialTheme.colorScheme.onPrimary
                    future -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
        }
        Spacer(Modifier.height(3.dp))
        Row(Modifier.height(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            dots.take(4).forEach { Box(Modifier.size(6.dp).clip(CircleShape).background(it)) }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, today: LocalDate, color: Color, done: Boolean, onToggle: (LocalDate) -> Unit) {
    val future = date.isAfter(today)
    val textColor = when {
        done -> Color.White
        future -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (done) color else Color.Transparent)
            .then(if (date == today) Modifier.border(2.dp, color, CircleShape) else Modifier)
            .clickable(enabled = !future) { onToggle(date) },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (date == today || done) FontWeight.Bold else FontWeight.Normal,
            color = textColor,
        )
    }
}
