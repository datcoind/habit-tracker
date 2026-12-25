package com.example.base.domain.habit

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class HabitTimezoneStreakTest {
    @Test fun earnedBestAndCompletedDaysDoNotDisappearWhenTheLocalDateMovesBack() {
        val h=Habit("read","Read",created="2026-12-20",completedDates=setOf("2026-12-20","2026-12-21"))
        val afterWestboundFlight=CalculateHistoryUseCase()(listOf(h),LocalDate.parse("2026-12-20"))
        assertEquals(2,afterWestboundFlight.bestStreak)
        assertEquals(2,afterWestboundFlight.completions)
    }
    @Test fun unrelatedFarFutureBackupEntriesDoNotExtendTheCurrentStreak() {
        val h=Habit("read","Read",created="2026-12-20",completedDates=setOf("2026-12-20","2040-01-01"))
        assertEquals(1,CalculateHistoryUseCase()(listOf(h),LocalDate.parse("2026-12-20")).completions)
    }
    @Test fun flexibleWeekQuotaUsesTheConfiguredFirstDay() {
        val h=Habit("read","Read",created="2026-12-20",period=HabitPeriod.WEEK,frequency=1,completedDates=setOf("2026-12-20"))
        val sundayWeek=CalculateHistoryUseCase()(listOf(h),LocalDate.parse("2026-12-21"),7)
        assertEquals(1,sundayWeek.scheduledCount)
    }
    @Test fun skippedCalendarDateRemainsMissedUnderStrictLocalCalendarPolicy() {
        val h=Habit("read","Read",created="2026-12-20",completedDates=setOf("2026-12-20","2026-12-22"))
        assertEquals(1,CalculateHistoryUseCase()(listOf(h),LocalDate.parse("2026-12-22")).currentStreak)
    }
}
