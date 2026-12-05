package app.ritm.habits.domain

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * A habit. [days] are the ISO days of the week it is scheduled on (1 = Monday … 7 = Sunday);
 * [reminder] is "HH:mm" or null; [color] is an index into the app palette.
 * Dates are stored as ISO strings so the JSON stays readable.
 */
@Serializable
data class Habit(
    val id: String,
    val name: String,
    val emoji: String,
    val color: Int,
    val days: Set<Int> = ALL_DAYS,
    val reminder: String? = null,
    val createdAt: String,
) {
    val created: LocalDate get() = LocalDate.parse(createdAt)
    val reminderTime: LocalTime? get() = reminder?.let(LocalTime::parse)

    fun isScheduledOn(date: LocalDate): Boolean = date.dayOfWeek.value in days

    companion object {
        val ALL_DAYS: Set<Int> = DayOfWeek.entries.map { it.value }.toSet()
    }
}

/** Everything the app stores: the habits (in display order) and, per habit id, the dates it was done. */
@Serializable
data class HabitsData(
    val habits: List<Habit> = emptyList(),
    val checks: Map<String, Set<String>> = emptyMap(),
) {
    fun doneDates(habitId: String): Set<LocalDate> =
        checks[habitId].orEmpty().mapTo(HashSet(), LocalDate::parse)

    fun isDone(habitId: String, date: LocalDate): Boolean =
        checks[habitId]?.contains(date.toString()) == true

    fun habit(id: String): Habit? = habits.firstOrNull { it.id == id }
}
