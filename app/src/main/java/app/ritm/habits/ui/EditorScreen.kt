package app.ritm.habits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ritm.habits.R
import app.ritm.habits.domain.Habit
import java.time.LocalDate
import java.time.LocalTime

private val Emojis = listOf(
    "💧", "🏃", "🧘", "📚", "🥗", "😴", "💪", "🚶",
    "🦷", "💊", "✍️", "🎸", "🧠", "🌿", "☀️", "🚭",
    "📵", "💰", "🧹", "🙏", "🎨", "🍎", "🚴", "❤️",
)

private val WeekdaysOnly = setOf(1, 2, 3, 4, 5)
private val WeekendOnly = setOf(6, 7)

/**
 * Create or edit a habit: name, emoji, color, the days it is due and an optional reminder.
 * [onRequestNotifications] is called when a reminder is turned on (Android 13+ permission).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    habit: Habit?,
    newHabitColor: Int,
    today: LocalDate,
    onSave: (Habit) -> Unit,
    onBack: () -> Unit,
    onRequestNotifications: () -> Unit,
    contentPadding: PaddingValues,
) {
    var name by rememberSaveable { mutableStateOf(habit?.name ?: "") }
    var emoji by rememberSaveable { mutableStateOf(habit?.emoji ?: Emojis.first()) }
    var color by rememberSaveable { mutableStateOf(habit?.color ?: newHabitColor) }
    var days by rememberSaveable { mutableStateOf((habit?.days ?: Habit.ALL_DAYS).toList()) }
    var reminder by rememberSaveable { mutableStateOf(habit?.reminder) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }

    val canSave = name.isNotBlank() && days.isNotEmpty()
    fun save() {
        if (!canSave) return
        onSave(
            Habit(
                id = habit?.id ?: app.ritm.habits.data.HabitStore.newId(),
                name = name.trim(),
                emoji = emoji,
                color = color,
                days = days.toSet(),
                reminder = reminder,
                createdAt = habit?.createdAt ?: today.toString(),
            ),
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
            .imePadding(),
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
            Text(
                stringResource(if (habit == null) R.string.new_habit else R.string.edit_habit),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiBadge(emoji, habitColor(color), size = 64.dp)
                Spacer(Modifier.width(14.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text(stringResource(R.string.habit_name)) },
                    placeholder = { Text(stringResource(R.string.habit_name_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f),
                )
            }

            SectionTitle(stringResource(R.string.icon))
            FlowRow(maxItemsInEachRow = 8, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Emojis.forEach { e ->
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (e == emoji) habitColor(color).copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerLow)
                            .clickable { emoji = e },
                        contentAlignment = Alignment.Center,
                    ) { Text(e, fontSize = 20.sp) }
                }
            }

            SectionTitle(stringResource(R.string.color))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                HabitColors.forEachIndexed { index, c ->
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(c)
                            .then(if (index == color) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                            .clickable { color = index },
                    )
                }
            }

            SectionTitle(stringResource(R.string.repeat))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(days.toSet() == Habit.ALL_DAYS, { days = Habit.ALL_DAYS.toList() }, { Text(stringResource(R.string.every_day)) })
                FilterChip(days.toSet() == WeekdaysOnly, { days = WeekdaysOnly.toList() }, { Text(stringResource(R.string.weekdays)) })
                FilterChip(days.toSet() == WeekendOnly, { days = WeekendOnly.toList() }, { Text(stringResource(R.string.weekend)) })
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                weekdayLetters().forEachIndexed { i, letter ->
                    val day = i + 1
                    val on = day in days
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(if (on) habitColor(color) else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { days = if (on) days - day else (days + day).sorted() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(letter, style = MaterialTheme.typography.labelLarge, color = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (days.isEmpty()) {
                Text(
                    stringResource(R.string.pick_one_day),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            SectionTitle(stringResource(R.string.reminder))
            Card(Modifier.fillMaxWidth(), onClick = if (reminder != null) ({ pickingTime = true }) else null) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_bell), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.daily_reminder), style = MaterialTheme.typography.titleSmall)
                        Text(
                            reminder ?: stringResource(R.string.reminder_off),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (reminder != null) habitColor(color) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = reminder != null,
                        onCheckedChange = { on ->
                            if (on) {
                                reminder = "09:00"
                                pickingTime = true
                                onRequestNotifications()
                            } else {
                                reminder = null
                            }
                        },
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        Button(
            onClick = ::save,
            enabled = canSave,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = contentPadding.calculateBottomPadding() + 16.dp)
                .height(54.dp),
        ) {
            Text(stringResource(R.string.save))
        }
    }

    if (pickingTime) {
        TimeDialog(
            initial = reminder?.let(LocalTime::parse) ?: LocalTime.of(9, 0),
            onDismiss = { pickingTime = false },
            onPick = {
                reminder = "%02d:%02d".format(it.hour, it.minute)
                pickingTime = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(initial: LocalTime, onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton({ onPick(LocalTime.of(state.hour, state.minute)) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
        text = { TimePicker(state) },
    )
}
