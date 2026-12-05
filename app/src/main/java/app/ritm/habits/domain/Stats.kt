package app.ritm.habits.domain

import java.time.LocalDate

/** The numbers shown for one habit. [rate30] is 0..1, or null when nothing was due yet. */
data class HabitStats(
    val currentStreak: Int,
    val bestStreak: Int,
    val totalDone: Int,
    val rate30: Float?,
)

object Stats {

    /**
     * The current streak: done days in a row, ending today. Today not done yet does not
     * break it (the day is not over), and neither do unscheduled days. A day done
     * although unscheduled counts as a bonus.
     */
    fun currentStreak(habit: Habit, done: Set<LocalDate>, today: LocalDate): Int {
        var streak = 0
        var day = today
        val start = minOf(habit.created, done.minOrNull() ?: habit.created)
        while (!day.isBefore(start)) {
            when {
                day in done -> streak++
                day == today -> Unit
                habit.isScheduledOn(day) -> return streak
            }
            day = day.minusDays(1)
        }
        return streak
    }

    /** The longest run of done days; unscheduled days don't break it. */
    fun bestStreak(habit: Habit, done: Set<LocalDate>, today: LocalDate): Int {
        if (done.isEmpty()) return 0
        var best = 0
        var run = 0
        var day = minOf(habit.created, done.min())
        while (!day.isAfter(today)) {
            when {
                day in done -> {
                    run++
                    best = maxOf(best, run)
                }
                day == today -> Unit
                habit.isScheduledOn(day) -> run = 0
            }
            day = day.plusDays(1)
        }
        return best
    }

    /**
     * Share of scheduled days done in the last [days] days, from the habit's creation at most.
     * Today counts only once it is done.
     */
    fun rate(habit: Habit, done: Set<LocalDate>, today: LocalDate, days: Int = 30): Float? {
        var due = 0
        var hit = 0
        for (i in 0 until days) {
            val day = today.minusDays(i.toLong())
            if (day.isBefore(habit.created)) break
            if (!habit.isScheduledOn(day)) continue
            if (day == today && day !in done) continue
            due++
            if (day in done) hit++
        }
        return if (due == 0) null else hit.toFloat() / due
    }

    fun forHabit(habit: Habit, data: HabitsData, today: LocalDate): HabitStats {
        val done = data.doneDates(habit.id)
        return HabitStats(
            currentStreak = currentStreak(habit, done, today),
            bestStreak = bestStreak(habit, done, today),
            totalDone = done.count { !it.isAfter(today) },
            rate30 = rate(habit, done, today),
        )
    }

    /** The habits due on [date]: scheduled that weekday and already created. */
    fun dueOn(data: HabitsData, date: LocalDate): List<Habit> =
        data.habits.filter { !date.isBefore(it.created) && it.isScheduledOn(date) }

    /** Share of the habits due on [date] that were done (null = nothing due). For the overall heatmap. */
    fun dayScore(data: HabitsData, date: LocalDate): Float? {
        val due = dueOn(data, date)
        if (due.isEmpty()) return null
        return due.count { data.isDone(it.id, date) }.toFloat() / due.size
    }
}
