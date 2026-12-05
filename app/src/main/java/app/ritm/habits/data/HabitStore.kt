package app.ritm.habits.data

import android.content.Context
import android.util.AtomicFile
import app.ritm.habits.domain.Habit
import app.ritm.habits.domain.HabitsData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.util.UUID

/**
 * The single source of truth: one small JSON file, kept in memory as a [StateFlow].
 * Writes go through [update] (serialized by a mutex, written atomically), and every
 * change calls [onChange] so the widget and the reminders follow.
 */
class HabitStore(context: Context, private val onChange: suspend (HabitsData) -> Unit) {

    private val file = AtomicFile(File(context.filesDir, "habits.json"))
    private val mutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _data = MutableStateFlow(read())
    val data: StateFlow<HabitsData> = _data.asStateFlow()

    private fun read(): HabitsData = try {
        json.decodeFromString(HabitsData.serializer(), file.readFully().decodeToString())
    } catch (_: Exception) {
        HabitsData()
    }

    private suspend fun update(transform: (HabitsData) -> HabitsData) {
        val changed = mutex.withLock {
            val old = _data.value
            val new = transform(old)
            if (new == old) return@withLock null
            withContext(Dispatchers.IO) {
                val out = file.startWrite()
                try {
                    out.write(json.encodeToString(HabitsData.serializer(), new).encodeToByteArray())
                    file.finishWrite(out)
                } catch (e: Exception) {
                    file.failWrite(out)
                    throw e
                }
            }
            _data.value = new
            new
        } ?: return
        onChange(changed)
    }

    suspend fun save(habit: Habit) = update { data ->
        val exists = data.habits.any { it.id == habit.id }
        data.copy(
            habits = if (exists) data.habits.map { if (it.id == habit.id) habit else it } else data.habits + habit,
        )
    }

    suspend fun delete(habitId: String) = update { data ->
        data.copy(habits = data.habits.filterNot { it.id == habitId }, checks = data.checks - habitId)
    }

    suspend fun setDone(habitId: String, date: LocalDate, done: Boolean) = update { data ->
        val dates = data.checks[habitId].orEmpty()
        val newDates = if (done) dates + date.toString() else dates - date.toString()
        data.copy(checks = data.checks + (habitId to newDates))
    }

    suspend fun toggle(habitId: String, date: LocalDate) =
        setDone(habitId, date, !_data.value.isDone(habitId, date))

    companion object {
        fun newId(): String = UUID.randomUUID().toString()
    }
}
