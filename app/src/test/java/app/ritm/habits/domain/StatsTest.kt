package app.ritm.habits.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StatsTest {

    // 2026-12-07 is a Monday.
    private val monday = LocalDate.of(2026, 12, 7)
    private fun habit(days: Set<Int> = Habit.ALL_DAYS, created: LocalDate = monday.minusDays(30)) =
        Habit(id = "h", name = "Test", emoji = "💧", color = 0, days = days, createdAt = created.toString())

    private fun dates(vararg offsets: Long) = offsets.map { monday.plusDays(it) }.toSet()

    @Test
    fun `today not done yet does not break the streak`() {
        val done = dates(-3, -2, -1)
        assertEquals(3, Stats.currentStreak(habit(), done, monday))
        assertEquals(4, Stats.currentStreak(habit(), done + monday, monday))
    }

    @Test
    fun `a missed scheduled day breaks the streak`() {
        val done = dates(-4, -3, -1)
        assertEquals(1, Stats.currentStreak(habit(), done, monday))
        assertEquals(2, Stats.bestStreak(habit(), done, monday))
    }

    @Test
    fun `unscheduled days are skipped`() {
        // Weekdays only: Friday done, weekend skipped, Monday done.
        val weekdays = habit(days = setOf(1, 2, 3, 4, 5))
        val done = dates(-4, -3) + monday
        assertEquals(3, Stats.currentStreak(weekdays, done, monday))
    }

    @Test
    fun `rate counts only scheduled days since creation`() {
        val new = habit(created = monday.minusDays(3))
        val done = dates(-3, -1)
        assertEquals(2f / 3f, Stats.rate(new, done, monday)!!, 0.001f)
        assertNull(Stats.rate(habit(created = monday), emptySet(), monday))
    }

    @Test
    fun `day score is the share of due habits done`() {
        val a = habit().copy(id = "a")
        val b = habit().copy(id = "b")
        val data = HabitsData(listOf(a, b), mapOf("a" to setOf(monday.toString())))
        assertEquals(0.5f, Stats.dayScore(data, monday)!!, 0.001f)
    }
}
