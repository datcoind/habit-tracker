package com.example.base.domain.habit

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class HabitScheduleTest {
    private val thursday = LocalDate.parse("2026-12-24")

    private fun habit() = Habit("a", "Read", created = "2026-12-20")

    @Test
    fun specificDaysAndEndDateControlVisibility() {
        val h = habit().copy(days = 1 shl 3, endDate = "2026-12-31")
        assertTrue(h.isScheduledOn(thursday))
        assertFalse(h.isScheduledOn(thursday.minusDays(1)))
        assertFalse(h.isScheduledOn(thursday.plusDays(14)))
        assertFalse(h.isScheduledOn(thursday.minusDays(7)))
    }

    @Test
    fun oneTimeRemainsUntilCompletedAndKeepsItsCompletionDay() {
        val h = habit().copy(type = HabitType.ONE_TIME, completedDates = setOf("2026-12-24"))
        assertTrue(h.isScheduledOn(thursday))
        assertFalse(h.isScheduledOn(thursday.plusDays(1)))
    }

    @Test
    fun oneTimeDueDateHidesEarlyAndKeepsOverdueTaskVisibleUntilDone() {
        val h = habit().copy(type = HabitType.ONE_TIME, endDate = "2026-12-25")
        assertFalse(h.isScheduledOn(thursday))
        assertTrue(h.isScheduledOn(thursday.plusDays(1)))
        assertTrue(h.isScheduledOn(thursday.plusDays(2)))
        assertFalse(
            h.copy(completedDates = setOf("2026-12-25")).isScheduledOn(thursday.plusDays(2))
        )
    }

    @Test
    fun periodsCountOnlyRecordsInCurrentPeriod() {
        val h =
            habit()
                .copy(
                    period = HabitPeriod.WEEK,
                    frequency = 3,
                    completedDates = setOf("2026-12-20", "2026-12-21", "2026-12-24", "2026-12-28"),
                )
        assertEquals(2, h.periodCompletions(thursday))
        assertEquals(4, h.copy(period = HabitPeriod.MONTH).periodCompletions(thursday))
    }

    @Test
    fun dayOffSettlesTheScheduleAndPreservesTheStreak() {
        val h =
            habit()
                .copy(
                    completedDates = setOf("2026-12-21", "2026-12-23"),
                    skippedDates = setOf("2026-12-22"),
                )
        val result = CalculateHistoryUseCase()(listOf(h), thursday)
        assertEquals(3, result.currentStreak)
        assertEquals(3, result.perfectDays)
        assertEquals(3, result.completions)
    }

    @Test
    fun calendarGapBreaksGlobalStreakLikeReference() {
        val h =
            habit()
                .copy(
                    days = (1 shl 0) or (1 shl 2),
                    completedDates = setOf("2026-12-21", "2026-12-23"),
                )
        assertEquals(1, CalculateHistoryUseCase()(listOf(h), thursday).currentStreak)
    }

    @Test
    fun invalidSchedulesAndProgressAreRejected() {
        listOf(
                habit().copy(days = 0),
                habit().copy(dayPart = 4),
                habit().copy(goal = 0),
                habit().copy(reminder = 1440),
                habit().copy(period = HabitPeriod.WEEK, frequency = 8),
                habit().copy(endDate = "2026-12-19"),
            )
            .forEach { assertThrows(IllegalArgumentException::class.java) { it.validated() } }
    }
}
