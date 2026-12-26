package com.example.base.domain.habit

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class HabitSetupTest {
    @Test
    fun multipleTargetsKeepSelectionOrderAndCannotRemoveTheLast() {
        assertEquals(listOf(0, 3), toggleHabitTarget(listOf(0), 3))
        assertEquals(listOf(3), toggleHabitTarget(listOf(0, 3), 0))
        assertEquals(listOf(3), toggleHabitTarget(listOf(3), 3))
        assertEquals(listOf(3, 0), toggleHabitTarget(listOf(3), 0))
    }

    @Test
    fun legacyTargetAndInvalidSelectionsHaveSafeFallbacks() {
        assertEquals(listOf(4), HabitProfile(target = 4).selectedTargets)
        assertEquals(listOf(2, 0), normalizeHabitTargets(listOf(2, 2, -1, 0, 8)))
        assertEquals(listOf(5), normalizeHabitTargets(emptyList(), 5))
    }

    @Test
    fun firstHabitPreservesRealPresetGoalAndRepeatWithoutInventingRecords() {
        val template =
            Habit(
                "template",
                "Water",
                created = "2020-01-01",
                icon = 59,
                days = 31,
                goalType = HabitGoal.REPETITIONS,
                goal = 8,
                completedDates = setOf("2020-01-01"),
            )
        val habit =
            BuildFirstHabitUseCase()(
                HabitProfile(firstHabit = "  Water  ", goal = 0),
                template,
                "new",
                LocalDate.of(2026, 12, 25),
            )!!
        assertEquals("new", habit.id)
        assertEquals("Water", habit.name)
        assertEquals(8, habit.goal)
        assertEquals(HabitGoal.REPETITIONS, habit.goalType)
        assertEquals(31, habit.days)
        assertTrue(habit.completedDates.isEmpty())
        assertTrue(habit.progress.isEmpty())
    }

    @Test
    fun customHabitHasSmileAndNoGoalUnlessTimeWasConfigured() {
        val useCase = BuildFirstHabitUseCase()
        val day = LocalDate.of(2026, 12, 25)
        val custom = useCase(HabitProfile(firstHabit = "Read", goal = 0), null, "id", day)!!
        assertEquals(39, custom.icon)
        assertEquals(HabitGoal.OFF, custom.goalType)
        val timed = useCase(HabitProfile(firstHabit = "Walk", goal = 25), null, "id", day)!!
        assertEquals(HabitGoal.DURATION, timed.goalType)
        assertEquals(25, timed.goal)
        assertEquals(25, timed.minutes)
        assertNull(useCase(HabitProfile(firstHabit = " "), null, "id", day))
    }

    @Test
    fun noTimeGoalRemovesAPresetDurationGoal() {
        val day = LocalDate.of(2026, 12, 25)
        val preset =
            Habit(
                "template",
                "Walk",
                created = day.toString(),
                goalType = HabitGoal.DURATION,
                goal = 30,
                minutes = 30,
            )
        val habit =
            BuildFirstHabitUseCase()(
                HabitProfile(firstHabit = "Walk", goal = 0),
                preset,
                "id",
                day,
            )!!
        assertEquals(HabitGoal.OFF, habit.goalType)
        assertEquals(0, habit.minutes)
    }

    @Test
    fun restartClearsOnlyTrackingAndBeginsOnTheNewLocalDay() {
        val h =
            Habit(
                "a",
                "Water",
                created = "2026-12-20",
                icon = 59,
                color = 3,
                days = 31,
                dayPart = 2,
                goalType = HabitGoal.REPETITIONS,
                goal = 8,
                reminder = 540,
                endDate = "2026-12-24",
                completedDates = setOf("2026-12-20"),
                skippedDates = setOf("2026-12-21"),
                progress = mapOf("2026-12-20" to 8),
                lastProgress = mapOf("2026-12-20" to 2),
                notes = mapOf("2026-12-20" to HabitNote("Saved", 3)),
            )
        val restarted = h.restartedOn(LocalDate.parse("2026-12-25"))
        assertEquals("a", restarted.id)
        assertEquals("2026-12-25", restarted.created)
        assertEquals(
            h.copy(
                created = "2026-12-25",
                endDate = null,
                completedDates = emptySet(),
                skippedDates = emptySet(),
                progress = emptyMap(),
                lastProgress = emptyMap(),
                notes = emptyMap(),
            ),
            restarted,
        )
        assertFalse(restarted.isScheduledOn(LocalDate.parse("2026-12-24")))
    }
}
