package com.example.base.domain.habit

import java.time.LocalDate

/** An edit takes effect today; previous dates retain the schedule used for their records. */
data class HabitScheduleVersion(
    val effective: String,
    val type: HabitType,
    val days: Int,
    val period: HabitPeriod,
    val frequency: Int,
    val dayPart: Int,
    val goalType: HabitGoal,
    val goal: Int,
    val endDate: String?
)

fun Habit.scheduleVersion(effective: String) = HabitScheduleVersion(
    effective, type, days, period, frequency, dayPart, goalType, goal, endDate
)

fun Habit.forDate(date: LocalDate): Habit {
    val schedule =
        scheduleHistory.lastOrNull { !LocalDate.parse(it.effective).isAfter(date) } ?: return this
    return copy(
        type = schedule.type, days = schedule.days, period = schedule.period,
        frequency = schedule.frequency, dayPart = schedule.dayPart, goalType = schedule.goalType,
        goal = schedule.goal, endDate = schedule.endDate, scheduleHistory = emptyList()
    )
}

fun Habit.preservingScheduleHistory(previous: Habit?, today: LocalDate): Habit {
    if (previous == null) return this
    val effective = maxOf(today, LocalDate.parse(created)).toString()
    if (scheduleVersion(effective) == previous.scheduleVersion(effective)) {
        return copy(scheduleHistory = previous.scheduleHistory)
    }
    val old =
        previous.scheduleHistory.ifEmpty { listOf(previous.scheduleVersion(previous.created)) }
    return copy(scheduleHistory = (old.filter { it.effective != effective } + scheduleVersion(
        effective
    )).sortedBy { it.effective })
}
