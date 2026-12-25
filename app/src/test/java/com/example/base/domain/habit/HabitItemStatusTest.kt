package com.example.base.domain.habit

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class HabitItemStatusTest {
    private val today=LocalDate.parse("2026-12-24")
    private val daily=Habit("a","Read",created="2026-12-20")
    @Test fun referenceExampleCreatedDecember23ViewedOnDecember25() {
        val h=Habit("a","Read",created="2026-12-23")
        val today=LocalDate.parse("2026-12-25")
        assertEquals(HabitItemStatus.MISSED,h.itemStatus(LocalDate.parse("2026-12-23"),today))
        assertEquals(HabitItemStatus.MISSED,h.itemStatus(LocalDate.parse("2026-12-24"),today))
        assertEquals(HabitItemStatus.PENDING,h.itemStatus(today,today))
        assertEquals(HabitItemStatus.PLANNED,h.itemStatus(LocalDate.parse("2026-12-26"),today))
    }
    @Test fun dailyPastTodayAndFutureHaveDifferentStates() {
        assertEquals(HabitItemStatus.MISSED,daily.itemStatus(today.minusDays(1),today))
        assertEquals(HabitItemStatus.PENDING,daily.itemStatus(today,today))
        assertEquals(HabitItemStatus.PLANNED,daily.itemStatus(today.plusDays(1),today))
    }
    @Test fun daysOutsideTheRepeatMaskAreNotMissed() {
        val mondayOnly=daily.copy(days=1)
        assertEquals(HabitItemStatus.NOT_SCHEDULED,mondayOnly.itemStatus(today.minusDays(1),today))
        assertEquals(HabitItemStatus.MISSED,mondayOnly.itemStatus(LocalDate.parse("2026-12-21"),today))
    }
    @Test fun finishedAndSkippedOverrideAnElapsedDate() {
        val yesterday=today.minusDays(1)
        assertEquals(HabitItemStatus.FINISHED,daily.copy(completedDates=setOf(yesterday.toString())).itemStatus(yesterday,today))
        assertEquals(HabitItemStatus.SKIPPED,daily.copy(skippedDates=setOf(yesterday.toString())).itemStatus(yesterday,today))
    }
    @Test fun partialGoalOnPastDateIsStillMissed() {
        val h=daily.copy(goalType=HabitGoal.REPETITIONS,goal=8,progress=mapOf("2026-12-23" to 3))
        assertEquals(HabitItemStatus.MISSED,h.itemStatus(today.minusDays(1),today))
    }
    @Test fun flexibleWeekDoesNotMarkEveryUnusedDateMissedWhenThereIsTimeToFinish() {
        val h=daily.copy(period=HabitPeriod.WEEK,frequency=3)
        assertEquals(HabitItemStatus.PERIOD_REMAINING,h.itemStatus(LocalDate.parse("2026-12-22"),today))
        assertEquals(HabitItemStatus.MISSED,h.itemStatus(LocalDate.parse("2026-12-27"),LocalDate.parse("2026-12-28")))
    }
    @Test fun fullPeriodUsesItsOwnStatusAndLeavesDailyRecordsUntouched() {
        val h=daily.copy(period=HabitPeriod.WEEK,frequency=2,completedDates=setOf("2026-12-21","2026-12-22"))
        assertEquals(HabitItemStatus.QUOTA_MET,h.itemStatus(today,today))
        assertFalse(today.toString() in h.completedDates)
        assertEquals(HabitItemStatus.FINISHED,h.itemStatus(LocalDate.parse("2026-12-21"),today))
    }
    @Test fun monthAndYearQuotasResetAtTheirCalendarBoundary() {
        for(period in listOf(HabitPeriod.MONTH,HabitPeriod.YEAR)){
            val h=daily.copy(period=period,frequency=1,completedDates=setOf("2026-12-21"))
            assertEquals(HabitItemStatus.QUOTA_MET,h.itemStatus(today,today))
            assertEquals(HabitItemStatus.PENDING,h.itemStatus(LocalDate.parse("2027-01-01"),LocalDate.parse("2027-01-01")))
        }
    }
}
