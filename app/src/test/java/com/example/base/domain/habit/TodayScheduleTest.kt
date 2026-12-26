package com.example.base.domain.habit

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class TodayScheduleTest {
    private val date = LocalDate.parse("2026-12-24")

    @Test
    fun weeksPageAcrossMonthYearAndLeapDay() {
        val calendar = WeekCalendar(date, 7)
        assertEquals(LocalDate.parse("2026-12-20"), calendar.start(calendar.center))
        assertEquals(LocalDate.parse("2026-12-27"), calendar.start(calendar.center + 1))
        for (day in listOf("2027-01-01", "2024-02-29", "2026-12-19")) {
            val d = LocalDate.parse(day)
            val start = calendar.start(calendar.page(d))
            assertFalse(d.isBefore(start))
            assertTrue(d.isBefore(start.plusDays(7)))
        }
    }

    @Test
    fun changingFirstWeekdayRealignsTheSameSelectedDate() {
        assertEquals(LocalDate.parse("2026-12-21"), WeekCalendar(date, 1).start(5200))
        assertEquals(LocalDate.parse("2026-12-20"), WeekCalendar(date, 7).start(5200))
    }

    @Test
    fun anytimeIsSharedButOtherDayPartsStayInTheirChosenView() {
        val habit = Habit("a", "Read", created = date.toString())
        for (filter in 0..3) assertTrue(habit.matchesDayPart(filter))
        for (part in 1..3) for (filter in 0..3) {
            assertEquals(
                filter == 0 || part == filter,
                habit.copy(dayPart = part).matchesDayPart(filter),
            )
        }
    }

    @Test
    fun monthlyAndYearlyHabitsBelongToLongTermRatherThanEveryDayPart() {
        val h = Habit("a", "Read", created = date.toString(), period = HabitPeriod.MONTH)
        assertTrue(h.matchesDayPart(0))
        assertTrue(h.matchesDayPart(4))
        for (part in 1..3) assertFalse(h.matchesDayPart(part))
    }

    @Test
    fun everyAvailableIconCanBeSavedIncludingLastFive() {
        for (icon in 201..205) Habit("a", "Read", created = date.toString(), icon = icon)
            .validated()
    }

    @Test
    fun flexibleQuotaStopsBlockingSubsequentDaysAndRestartsNextPeriod() {
        val habit =
            Habit(
                "a",
                "Read",
                created = "2026-12-21",
                period = HabitPeriod.WEEK,
                frequency = 2,
                completedDates = setOf("2026-12-21"),
                skippedDates = setOf("2026-12-22"),
            )
        assertTrue(habit.isRequiredOn(date.minusDays(2)))
        assertFalse(habit.isRequiredOn(date))
        assertTrue(habit.isRequiredOn(LocalDate.parse("2026-12-28")))
    }
}
