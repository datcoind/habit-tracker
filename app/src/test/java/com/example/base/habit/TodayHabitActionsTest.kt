package com.example.base.habit

import com.example.base.domain.habit.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class TodayHabitActionsTest {
    private val day = LocalDate.of(2026, 12, 25)
    private val habit = Habit("h", "Read", created = "2026-12-23")

    @Test
    fun pendingOffersDayOffAndEdit() {
        assertEquals(
            listOf(TodayHabitAction.TAKE_DAY_OFF, TodayHabitAction.EDIT),
            habit.todayActions(day, day),
        )
    }

    @Test
    fun finishedOffersUndoNoteEdit() {
        assertEquals(
            listOf(TodayHabitAction.UNDO, TodayHabitAction.TAKE_NOTE, TodayHabitAction.EDIT),
            habit.copy(completedDates = setOf(day.toString())).todayActions(day, day),
        )
    }

    @Test
    fun finishedGoalCanContinue() {
        assertEquals(
            TodayHabitAction.CONTINUE,
            habit
                .copy(goalType = HabitGoal.REPETITIONS, completedDates = setOf(day.toString()))
                .todayActions(day, day)
                .last(),
        )
    }

    @Test
    fun partialCanUndo() {
        assertEquals(
            TodayHabitAction.UNDO,
            habit.copy(progress = mapOf(day.toString() to 2)).todayActions(day, day).first(),
        )
    }

    @Test
    fun oneTimeCannotSkipAndFutureHasNoRecordMenu() {
        assertEquals(
            listOf(TodayHabitAction.EDIT),
            habit.copy(type = HabitType.ONE_TIME).todayActions(day, day),
        )
        assertTrue(habit.todayActions(day.plusDays(1), day).isEmpty())
    }
}
