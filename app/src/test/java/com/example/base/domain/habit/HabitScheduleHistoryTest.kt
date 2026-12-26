package com.example.base.domain.habit

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class HabitScheduleHistoryTest {
    private val today = LocalDate.parse("2026-12-24")

    @Test
    fun editingTheSchedulePreservesEarlierStreakDaysAndGoals() {
        val old =
            Habit(
                "a",
                "Read",
                created = "2026-12-21",
                completedDates = setOf("2026-12-21", "2026-12-22", "2026-12-23"),
                goal = 2,
            )
        val edited =
            old.copy(days = 1 shl 3, dayPart = 3, goal = 8)
                .preservingScheduleHistory(old, today)
                .validated()
        val yesterday = edited.forDate(today.minusDays(1))
        assertEquals(127, yesterday.days)
        assertEquals(2, yesterday.goal)
        assertEquals(0, yesterday.dayPart)
        assertEquals(8, edited.forDate(today).goal)
        assertTrue(edited.isScheduledOn(today.minusDays(1)))
        assertEquals(3, CalculateHistoryUseCase()(listOf(edited), today).currentStreak)
    }

    @Test
    fun repeatedSameDayEditsReplaceOnlyTodaysVersion() {
        val initial = Habit("a", "Read", created = "2026-12-20")
        val first = initial.copy(days = 3).preservingScheduleHistory(initial, today)
        val second = first.copy(days = 7).preservingScheduleHistory(first, today)
        assertEquals(2, second.scheduleHistory.size)
        assertEquals(127, second.forDate(today.minusDays(1)).days)
        assertEquals(7, second.forDate(today).days)
        assertEquals(
            second.scheduleHistory,
            second.copy(name = "New name").preservingScheduleHistory(second, today).scheduleHistory,
        )
    }
}
