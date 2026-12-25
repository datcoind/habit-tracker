package com.example.base.domain.habit

import java.time.LocalDate

enum class TodayHabitAction { UNDO, TAKE_DAY_OFF, TAKE_NOTE, EDIT, CONTINUE }

fun Habit.todayActions(date: LocalDate, today: LocalDate): List<TodayHabitAction> {
    if (date.isAfter(today)) return emptyList()
    val h = forDate(date)
    val settled = date.toString() in completedDates || date.toString() in skippedDates
    return buildList {
        if ((settled && h.type != HabitType.NEGATIVE) || (!settled && (h.type == HabitType.NEGATIVE || (progress[date.toString()]
                ?: 0) > 0))
        ) add(TodayHabitAction.UNDO)
        if (!settled && h.type != HabitType.ONE_TIME) add(TodayHabitAction.TAKE_DAY_OFF)
        if (settled) add(TodayHabitAction.TAKE_NOTE)
        add(TodayHabitAction.EDIT)
        if (date.toString() in completedDates && h.goalType != HabitGoal.OFF) add(TodayHabitAction.CONTINUE)
    }
}
