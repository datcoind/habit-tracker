package com.example.base.habit

import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.data.habit.LocalHabitRepository
import com.example.base.domain.habit.*
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class HabitCreationPersistenceTest {
    @Test
    fun settingsProgressSkipNoteAndEditSurviveReload() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "habit_creation_test_" + System.nanoTime()
        val prefs = context.getSharedPreferences(key, 0)
        try {
            val repository = LocalHabitRepository(context, key)
            val today = LocalDate.now().toString()
            val h =
                Habit(
                    "test",
                    "Water",
                    created = today,
                    type = HabitType.REGULAR,
                    icon = 59,
                    color = 9,
                    days = 127,
                    dayPart = 2,
                    goalType = HabitGoal.REPETITIONS,
                    goal = 8,
                    reminder = 600,
                    encouragement = "Keep going",
                )
            repository.saveHabit(h)
            repository.recordProgress(h.id, today, 3)
            assertFalse(today in repository.habits.value.single().completedDates)
            repository.recordProgress(h.id, today, 8)
            assertTrue(today in repository.habits.value.single().completedDates)
            repository.saveNote(h.id, today, HabitNote("Good day", 4))
            repository.skip(h.id, today)
            val skipped = LocalHabitRepository(context, key).habits.value.single()
            assertTrue(today in skipped.skippedDates)
            assertTrue(skipped.completedDates.isEmpty())
            assertEquals(HabitNote("Good day", 4), skipped.notes[today])
            assertEquals(9, skipped.color)
            assertEquals(600, skipped.reminder)
            repository.skip(h.id, today)
            repository.toggle(h.id, today)
            val done = repository.habits.value.single()
            repository.saveHabit(done.copy(name = "Water edited", dayPart = 3))
            val restored = LocalHabitRepository(context, key).habits.value.single()
            assertEquals("Water edited", restored.name)
            assertTrue(today in restored.completedDates)
            assertEquals(3, restored.dayPart)
        } finally {
            prefs.edit().clear().commit()
        }
    }

    @Test
    fun editingScheduleKeepsHistoricalSettingsAfterReload() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "habit_schedule_test_" + System.nanoTime()
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        try {
            val repository = LocalHabitRepository(context, key)
            val h =
                Habit(
                    "test",
                    "Read",
                    created = yesterday.toString(),
                    goalType = HabitGoal.REPETITIONS,
                    goal = 2,
                )
            repository.saveHabit(h)
            repository.recordProgress(h.id, yesterday.toString(), 2)
            repository.saveHabit(repository.habits.value.single().copy(goal = 8, dayPart = 3))
            val restored = LocalHabitRepository(context, key).habits.value.single()
            assertEquals(2, restored.forDate(yesterday).goal)
            assertEquals(8, restored.forDate(today).goal)
            assertTrue(yesterday.toString() in restored.completedDates)
        } finally {
            context.getSharedPreferences(key, 0).edit().clear().commit()
        }
    }

    @Test
    fun legacyJsonRemainsReadableAndFutureRecordsAreRejected() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "habit_legacy_test_" + System.nanoTime()
        val prefs = context.getSharedPreferences(key, 0)
        val today = LocalDate.now().toString()
        try {
            prefs
                .edit()
                .putString(
                    "habits",
                    """[{"id":"legacy","name":"Read","minutes":10,"created":"$today","dates":[]}]""",
                )
                .commit()
            val repository = LocalHabitRepository(context, key)
            assertEquals(HabitGoal.OFF, repository.habits.value.single().goalType)
            assertEquals(127, repository.habits.value.single().days)
            try {
                repository.recordProgress("legacy", LocalDate.now().plusDays(1).toString(), 1)
                fail("Future record accepted")
            } catch (_: IllegalArgumentException) {}
            repository.toggle("legacy", today)
            assertEquals(
                setOf(today),
                LocalHabitRepository(context, key).habits.value.single().completedDates,
            )
        } finally {
            prefs.edit().clear().commit()
        }
    }

    @Test
    fun lastProgressIncrementSurvivesReloadForUndo(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "habit_increment_test_${System.nanoTime()}"
        try {
            val repo = LocalHabitRepository(context, key)
            val day = LocalDate.now().toString()
            val h =
                Habit(
                    "increment",
                    "Read",
                    created = day,
                    goalType = HabitGoal.REPETITIONS,
                    goal = 8,
                )
            repo.saveHabit(h)
            repo.recordProgress(h.id, day, 2)
            repo.recordProgress(h.id, day, 5)
            val saved = LocalHabitRepository(context, key).habits.value.single()
            assertEquals(3, saved.lastProgress[day])
            assertEquals(5, saved.progress[day])
            repo.recordProgress(
                h.id,
                day,
                saved.progress.getValue(day) - saved.lastProgress.getValue(day),
            )
            assertEquals(2, repo.habits.value.single().progress[day])
            assertFalse(day in repo.habits.value.single().completedDates)
        } finally {
            context.getSharedPreferences(key, 0).edit().clear().commit()
        }
    }
}
