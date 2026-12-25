package com.example.base.domain.habit

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Anytime habits are shared by the three day-part views, as in the reference Today list. */
val Habit.displayDayPart: Int
    get() = if (period == HabitPeriod.MONTH || period == HabitPeriod.YEAR) 4 else dayPart

fun Habit.matchesDayPart(filter: Int): Boolean = filter == 0 ||
        (filter == 4 && displayDayPart == 4) ||
        (filter in 1..3 && (displayDayPart == 0 || displayDayPart == filter))

class WeekCalendar(private val anchor: LocalDate, val firstDay: Int) {
    val center = 5_200
    val pageCount = center * 2 + 1
    private val first = anchor.minusDays(((anchor.dayOfWeek.value - firstDay + 7) % 7).toLong())
    fun start(page: Int): LocalDate = first.plusWeeks((page - center).toLong())
    fun page(date: LocalDate): Int =
        (center + Math.floorDiv(ChronoUnit.DAYS.between(first, date), 7).toInt()).coerceIn(
            0,
            pageCount - 1
        )
}

fun Habit.periodSettledCount(date: LocalDate, firstDay: Int = 1): Int {
    require(firstDay in 1..7)
    val start = when (period) {
        HabitPeriod.DAYS -> date
        HabitPeriod.WEEK -> date.minusDays(((date.dayOfWeek.value - firstDay + 7) % 7).toLong())
        HabitPeriod.MONTH -> date.withDayOfMonth(1)
        HabitPeriod.YEAR -> date.withDayOfYear(1)
    }
    return (completedDates + skippedDates).count {
        val day = LocalDate.parse(it)
        !day.isBefore(start) && !day.isAfter(date)
    }
}
