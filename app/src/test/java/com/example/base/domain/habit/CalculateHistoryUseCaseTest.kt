package com.example.base.domain.habit

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class CalculateHistoryUseCaseTest {
    private val today=LocalDate.parse("2026-12-24")
    @Test fun streakNeedsEveryDueHabitAndAllowsAnUnfinishedToday() {
        val a=Habit("a","Read",created="2026-12-20",completedDates=setOf("2026-12-21","2026-12-22","2026-12-23"))
        val b=Habit("b","Walk",created="2026-12-22",completedDates=setOf("2026-12-22","2026-12-23"))
        val result=CalculateHistoryUseCase()(listOf(a,b),today)
        assertEquals(3,result.currentStreak)
        assertEquals(3,result.bestStreak)
        assertEquals(5,result.completions)
        assertEquals(3,result.perfectDays)
    }
    @Test fun missingOneHabitBreaksPerfectDayAndOldGapBreaksCurrentStreak() {
        val habits=listOf(Habit("a","Read",created="2026-12-20",completedDates=setOf("2026-12-20","2026-12-21","2026-12-22")),Habit("b","Walk",created="2026-12-20",completedDates=setOf("2026-12-20","2026-12-22")))
        val result=CalculateHistoryUseCase()(habits,today)
        assertEquals(0,result.currentStreak)
        assertEquals(1,result.bestStreak)
        assertEquals(2,result.perfectDays)
    }
    @Test fun archivedHabitDoesNotBlockLaterPerfectDays() {
        val a=Habit("a","Read",created="2026-12-20",completedDates=setOf("2026-12-22","2026-12-23","2026-12-24"))
        val b=Habit("b","Walk",created="2026-12-20",completedDates=setOf("2026-12-22"),archivedAt="2026-12-22")
        assertEquals(3,CalculateHistoryUseCase()(listOf(a,b),today).currentStreak)
    }
    @Test fun completionRateUsesAllScheduledHistoryInsteadOfOnlyToday() {
        val h=Habit("a","Read",created="2026-12-22",completedDates=setOf("2026-12-22"),skippedDates=setOf("2026-12-23"))
        val s=CalculateHistoryUseCase()(listOf(h),today)
        assertEquals(3,s.scheduledCount)
        assertEquals(2,s.finishedScheduledCount)
        assertEquals(2,s.currentStreak)
        assertEquals(2,s.perfectDaysThisWeek)
    }
    @Test fun weeklyTotalsRespectTheConfiguredFirstWeekday() {
        val h=Habit("a","Read",created="2026-12-20",completedDates=setOf("2026-12-20","2026-12-21"))
        assertEquals(1,CalculateHistoryUseCase()(listOf(h),today,1).thisWeek)
        assertEquals(2,CalculateHistoryUseCase()(listOf(h),today,7).thisWeek)
    }
    @Test fun emptyHistoryHasNoInventedAchievements() {
        assertEquals(HistorySummary(0,0,0,0,0),CalculateHistoryUseCase()(emptyList(),today))
    }
    @Test fun recommendationsAreStableAndOnlyUseAvailableJourneys() {
        val catalog=(1..12).map{Journey(it,"Journey $it","","",emptyList())}
        val useCase=RecommendJourneysUseCase()
        assertEquals(listOf(2,1,7),useCase(catalog,5).map{it.id})
        assertEquals(listOf(2),useCase(catalog.filter{it.id==2},5).map{it.id})
    }
}
