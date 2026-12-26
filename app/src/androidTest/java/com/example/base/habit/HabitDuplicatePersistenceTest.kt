package com.example.base.habit

import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.data.habit.LocalHabitRepository
import com.example.base.domain.habit.Habit
import java.time.LocalDate
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class HabitDuplicatePersistenceTest {
    @Test
    fun duplicateNamesAreBlockedAcrossConcurrentSavesAndReload() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "duplicate_test_${System.nanoTime()}"
        try {
            val repo = LocalHabitRepository(context, key)
            val today = LocalDate.now().toString()
            coroutineScope {
                (1..12)
                    .map { i ->
                        async(Dispatchers.Default) {
                            try {
                                repo.saveHabit(
                                    Habit(
                                        "h$i",
                                        if (i % 2 == 0) "  Drink   Water " else "drink water",
                                        created = today,
                                    )
                                )
                            } catch (_: IllegalArgumentException) {}
                        }
                    }
                    .awaitAll()
            }
            assertEquals(1, repo.habits.value.size)
            assertEquals(1, LocalHabitRepository(context, key).habits.value.size)
            val original = repo.habits.value.single()
            repo.toggle(original.id, today)
            repo.saveHabit(repo.habits.value.single().copy(color = 2))
            assertTrue(today in repo.habits.value.single().completedDates)
            try {
                repo.addHabit("DRINK WATER", 0)
            } catch (_: IllegalArgumentException) {}
            assertEquals(1, repo.habits.value.size)
        } finally {
            context.getSharedPreferences(key, 0).edit().clear().commit()
        }
    }

    @Test
    fun renamingOrRestoringCannotCollideWithAnActiveHabit() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "duplicate_edit_test_${System.nanoTime()}"
        try {
            val repo = LocalHabitRepository(context, key)
            val today = LocalDate.now().toString()
            val read = Habit("read", "Read", created = today)
            val walk = Habit("walk", "Walk", created = today)
            repo.saveHabit(read)
            repo.saveHabit(walk)
            try {
                repo.saveHabit(walk.copy(name = "READ"))
            } catch (_: IllegalArgumentException) {}
            assertEquals("Walk", repo.habits.value.first { it.id == "walk" }.name)
            repo.setArchived("read", true)
            repo.saveHabit(read.copy(id = "new"))
            try {
                repo.setArchived("read", false)
            } catch (_: IllegalArgumentException) {}
            assertNotNull(repo.habits.value.first { it.id == "read" }.archivedAt)
        } finally {
            context.getSharedPreferences(key, 0).edit().clear().commit()
        }
    }
}
