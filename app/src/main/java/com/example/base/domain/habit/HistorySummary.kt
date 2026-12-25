package com.example.base.domain.habit

import java.time.LocalDate

data class HistorySummary(
    val currentStreak: Int,
    val bestStreak: Int,
    val completions: Int,
    val thisWeek: Int,
    val perfectDays: Int,
    val scheduledCount: Int = 0,
    val finishedScheduledCount: Int = 0,
    val perfectDaysThisWeek: Int = 0
)

/** Reference Calendar: status 1 (finished) and 2 (day off) both settle a scheduled habit.
 * Streaks count consecutive calendar dates on which every scheduled habit is settled.
 * An unfinished today leaves yesterday's streak available until the day ends.
 */
class CalculateHistoryUseCase {
    operator fun invoke(habits: List<Habit>, today: LocalDate, firstDay: Int = 1): HistorySummary {
        require(firstDay in 1..7)
        val first = habits.minOfOrNull { LocalDate.parse(it.created) } ?: return HistorySummary(0, 0, 0, 0, 0)
        val monday = today.minusDays(((today.dayOfWeek.value - firstDay + 7) % 7).toLong())
        // Writers reject future check-ins. A saved date can nevertheless be ahead of the new
        // local date after a westbound flight (maximum world-zone difference is 26 hours).
        val latestEarned=habits.flatMap{it.completedDates+it.skippedDates}.map(LocalDate::parse)
            .filter{!it.isAfter(today.plusDays(2))}.maxOrNull()
        val through=maxOf(today,latestEarned?:today)
        val settled = habits.map { it.completedDates + it.skippedDates }
        val perfect = mutableSetOf<LocalDate>()
        var scheduled = 0
        var finished = 0
        var day = first
        while (!day.isAfter(through)) {
            val key = day.toString()
            val due = habits.indices.filter { habits[it].isRequiredOn(day,firstDay) }
            val done = due.count { key in settled[it] }
            scheduled += due.size
            finished += done
            if (due.isNotEmpty() && done == due.size) perfect += day
            day = day.plusDays(1)
        }
        var best = 0
        var run = 0
        var previous: LocalDate? = null
        perfect.forEach { date ->
            run = if (previous == date.minusDays(1)) run + 1 else 1
            best = maxOf(best, run)
            previous = date
        }
        var current = 0
        day = if (through in perfect) through else through.minusDays(1)
        while (day in perfect) { current++; day = day.minusDays(1) }
        val records = settled.flatMap { dates -> dates.map(LocalDate::parse) }.filter { !it.isAfter(through) }
        return HistorySummary(current, best, records.size, records.count { !it.isBefore(monday) && !it.isAfter(today) }, perfect.size,
            scheduled, finished, perfect.count { !it.isBefore(monday) && !it.isAfter(today) })
    }
}

/** Flexible habits stop blocking perfect days once their current period's quota is settled. */
fun Habit.isRequiredOn(date: LocalDate,firstDay:Int=1): Boolean {
    require(firstDay in 1..7)
    if (scheduleHistory.isNotEmpty()) return forDate(date).copy(scheduleHistory=emptyList()).isRequiredOn(date,firstDay)
    if (!isScheduledOn(date)) return false
    if (period == HabitPeriod.DAYS) return true
    val start = when (period) {
        HabitPeriod.WEEK -> date.minusDays(((date.dayOfWeek.value-firstDay+7)%7).toLong())
        HabitPeriod.MONTH -> date.withDayOfMonth(1)
        HabitPeriod.YEAR -> date.withDayOfYear(1)
        HabitPeriod.DAYS -> date
    }
    val before = (completedDates + skippedDates).count {
        val d = LocalDate.parse(it)
        !d.isBefore(start) && d.isBefore(date)
    }
    return before < frequency
}
