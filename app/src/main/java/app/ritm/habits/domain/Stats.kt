package app.ritm.habits.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * The numbers shown for one activity. Ritm is a journal, not a goal tracker:
 * it only counts what was done, it never judges what was not.
 */
data class HabitStats(
    val thisWeek: Int,
    val thisMonth: Int,
    val total: Int,
    val lastDone: LocalDate?,
)

object Stats {

    fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** How many of [done] fall in [from]..[to], both included. */
    fun countBetween(done: Set<LocalDate>, from: LocalDate, to: LocalDate): Int =
        done.count { !it.isBefore(from) && !it.isAfter(to) }

    fun forHabit(habit: Habit, data: HabitsData, today: LocalDate): HabitStats {
        val done = data.doneDates(habit.id).filterTo(HashSet()) { !it.isAfter(today) }
        return HabitStats(
            thisWeek = countBetween(done, weekStart(today), today),
            thisMonth = countBetween(done, today.withDayOfMonth(1), today),
            total = done.size,
            lastDone = done.maxOrNull(),
        )
    }

    /** The activities done on [date], in list order. */
    fun doneOn(data: HabitsData, date: LocalDate): List<Habit> =
        data.habits.filter { data.isDone(it.id, date) }

    /** All check-offs (any activity) in [from]..[to]. */
    fun checksBetween(data: HabitsData, from: LocalDate, to: LocalDate): Int =
        data.habits.sumOf { countBetween(data.doneDates(it.id), from, to) }

    /** Days in [from]..[to] with at least one activity done. */
    fun activeDays(data: HabitsData, from: LocalDate, to: LocalDate): Int {
        var days = 0
        var day = from
        while (!day.isAfter(to)) {
            if (data.habits.any { data.isDone(it.id, day) }) days++
            day = day.plusDays(1)
        }
        return days
    }

    /**
     * How full a day was, 0..1, for the overall heatmap: the activities done that day
     * over the number of activities. Only a shade of color, never shown as a number.
     */
    fun dayFullness(data: HabitsData, date: LocalDate): Float {
        if (data.habits.isEmpty()) return 0f
        return doneOn(data, date).size.toFloat() / data.habits.size
    }
}
