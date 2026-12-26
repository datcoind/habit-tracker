package com.example.base.domain.habit

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class HabitTimezoneStreakTest {
    @Test
    fun earnedBestAndCompletedDaysDoNotDisappearWhenTheLocalDateMovesBack() {
        val h =
            Habit(
                "read",
                "Read",
                created = "2026-12-20",
                completedDates = setOf("2026-12-20", "2026-12-21"),
            )
        val afterWestboundFlight =
            CalculateHistoryUseCase()(listOf(h), LocalDate.parse("2026-12-20"))
        assertEquals(2, afterWestboundFlight.bestStreak)
        assertEquals(2, afterWestboundFlight.completions)
    }

    @Test
    fun unrelatedFarFutureBackupEntriesDoNotExtendTheCurrentStreak() {
        val h =
            Habit(
                "read",
                "Read",
                created = "2026-12-20",
                completedDates = setOf("2026-12-20", "2040-01-01"),
            )
        assertEquals(
            1,
            CalculateHistoryUseCase()(listOf(h), LocalDate.parse("2026-12-20")).currentStreak,
        )
    }

    @Test
    fun futureEarnedDatesNeverPullCurrentStreakAheadOfTheLocalCalendar() {
        val h =
            Habit(
                "a",
                "Read",
                created = "2026-12-20",
                completedDates = setOf("2026-12-20", "2026-12-21", "2026-12-22"),
            )
        val result = CalculateHistoryUseCase()(listOf(h), LocalDate.parse("2026-12-20"))
        assertEquals(1, result.currentStreak)
        assertEquals(3, result.bestStreak)
        assertEquals(3, result.completions)
        assertEquals(1, result.scheduledCount)
        assertEquals(1, result.finishedScheduledCount)
    }

    @Test
    fun manualClockRewindRetainsLifetimeHistoryEvenBeyondTwoDays() {
        val h =
            Habit(
                "a",
                "Read",
                created = "2026-12-20",
                completedDates = setOf("2026-12-23", "2026-12-24", "2026-12-25"),
            )
        val result = CalculateHistoryUseCase()(listOf(h), LocalDate.parse("2026-12-21"))
        assertEquals(0, result.currentStreak)
        assertEquals(3, result.bestStreak)
        assertEquals(3, result.perfectDays)
        assertEquals(0, result.thisWeek)
        assertEquals(0, result.perfectDaysThisWeek)
    }

    @Test
    fun clockForwardThenBackRecomputesWithoutWritingMissedRecords() {
        val h =
            Habit(
                "a",
                "Read",
                created = "2026-12-20",
                completedDates = setOf("2026-12-23", "2026-12-24"),
            )
        val calculate = CalculateHistoryUseCase()
        assertEquals(2, calculate(listOf(h), LocalDate.parse("2026-12-25")).currentStreak)
        assertEquals(0, calculate(listOf(h), LocalDate.parse("2027-01-02")).currentStreak)
        assertEquals(2, calculate(listOf(h), LocalDate.parse("2026-12-25")).currentStreak)
        assertEquals(setOf("2026-12-23", "2026-12-24"), h.completedDates)
    }

    @Test
    fun firstLocalDayAfterTheDateLineCanPrecedeHabitCreation() {
        val h = Habit("a", "Read", created = "2026-12-26", completedDates = setOf("2026-12-26"))
        val s = CalculateHistoryUseCase()(listOf(h), LocalDate.parse("2026-12-24"))
        assertEquals(0, s.currentStreak)
        assertEquals(1, s.bestStreak)
        assertEquals(0, s.scheduledCount)
    }

    @Test
    fun flexibleWeekQuotaUsesTheConfiguredFirstDay() {
        val h =
            Habit(
                "read",
                "Read",
                created = "2026-12-20",
                period = HabitPeriod.WEEK,
                frequency = 1,
                completedDates = setOf("2026-12-20"),
            )
        val sundayWeek = CalculateHistoryUseCase()(listOf(h), LocalDate.parse("2026-12-21"), 7)
        assertEquals(1, sundayWeek.scheduledCount)
    }

    @Test
    fun skippedCalendarDateRemainsMissedUnderStrictLocalCalendarPolicy() {
        val h =
            Habit(
                "read",
                "Read",
                created = "2026-12-20",
                completedDates = setOf("2026-12-20", "2026-12-22"),
            )
        assertEquals(
            1,
            CalculateHistoryUseCase()(listOf(h), LocalDate.parse("2026-12-22")).currentStreak,
        )
    }
}
