package app.ritm.habits.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StatsTest {

    // 2026-12-09 is a Wednesday.
    private val today = LocalDate.of(2026, 12, 9)
    private fun habit(id: String = "h") =
        Habit(id = id, name = "Gym", emoji = "🏋️", color = 0, createdAt = "2026-10-01")

    private fun data(vararg checks: Pair<String, List<LocalDate>>) = HabitsData(
        habits = checks.map { habit(it.first) },
        checks = checks.associate { (id, dates) -> id to dates.map(LocalDate::toString).toSet() },
    )

    @Test
    fun `counts the week from Monday and the month from the 1st`() {
        val d = data("h" to listOf(today, today.minusDays(2), today.minusDays(3), today.minusDays(9)))
        val stats = Stats.forHabit(habit(), d, today)
        assertEquals(2, stats.thisWeek) // Monday 7 and Wednesday 9; Sunday 6 is last week.
        assertEquals(3, stats.thisMonth) // 9, 7, 6; November 30 is last month.
        assertEquals(4, stats.total)
        assertEquals(today, stats.lastDone)
    }

    @Test
    fun `future dates are not counted`() {
        val d = data("h" to listOf(today.plusDays(1)))
        val stats = Stats.forHabit(habit(), d, today)
        assertEquals(0, stats.total)
        assertNull(stats.lastDone)
    }

    @Test
    fun `active days and day fullness`() {
        val d = data("a" to listOf(today, today.minusDays(1)), "b" to listOf(today))
        assertEquals(2, Stats.activeDays(d, today.minusDays(6), today))
        assertEquals(3, Stats.checksBetween(d, today.minusDays(6), today))
        assertEquals(1f, Stats.dayFullness(d, today), 0.001f)
        assertEquals(0.5f, Stats.dayFullness(d, today.minusDays(1)), 0.001f)
        assertEquals(listOf("a", "b"), Stats.doneOn(d, today).map { it.id })
    }
}
