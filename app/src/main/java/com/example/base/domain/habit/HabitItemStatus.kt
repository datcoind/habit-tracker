package com.example.base.domain.habit

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class HabitItemStatus { NOT_SCHEDULED, PLANNED, PENDING, MISSED, FINISHED, SKIPPED, QUOTA_MET, PERIOD_REMAINING }

fun Habit.periodEnd(date: LocalDate, firstDay: Int = 1): LocalDate = when (period) {
    HabitPeriod.DAYS -> date
    HabitPeriod.WEEK -> date.plusDays((6 - (date.dayOfWeek.value - firstDay + 7) % 7).toLong())
    HabitPeriod.MONTH -> date.withDayOfMonth(date.lengthOfMonth())
    HabitPeriod.YEAR -> date.withDayOfYear(date.lengthOfYear())
}

fun Habit.periodTotalSettled(date: LocalDate, firstDay: Int = 1): Int =
    periodSettledCount(periodEnd(date, firstDay), firstDay)

/** Same precedence as reference TodayAdapter: day record first, flexible-period state second. */
fun Habit.itemStatus(date: LocalDate, today: LocalDate, firstDay: Int = 1): HabitItemStatus {
    require(firstDay in 1..7)
    val h = forDate(date)
    if (!h.isScheduledOn(date)) return HabitItemStatus.NOT_SCHEDULED
    if (date.toString() in h.completedDates) return HabitItemStatus.FINISHED
    if (date.toString() in h.skippedDates) return HabitItemStatus.SKIPPED
    if (h.period != HabitPeriod.DAYS && (h.progress[date.toString()] ?: 0) == 0) {
        val remaining = h.frequency - h.periodTotalSettled(date, firstDay)
        if (remaining <= 0) return HabitItemStatus.QUOTA_MET
        if (date.isBefore(today) && remaining <= ChronoUnit.DAYS.between(
                date,
                h.periodEnd(date, firstDay)
            )
        ) {
            return HabitItemStatus.PERIOD_REMAINING
        }
    }
    return when {
        date.isBefore(today) -> HabitItemStatus.MISSED
        date.isAfter(today) -> HabitItemStatus.PLANNED
        else -> HabitItemStatus.PENDING
    }
}
