package com.example.base.habit

import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.data.habit.LocalHabitRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

class LocalHabitRepositoryTest {
    @Test fun setupIsAtomicAndIdempotentAndCheckInSurvivesReload() = runBlocking {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val storage="habit_test_${UUID.randomUUID()}"
        try {
            val repository=LocalHabitRepository(context,storage)
            repository.finishSetup("Read a book",15)
            repository.finishSetup("Duplicate",20)
            assertTrue(repository.profile.value.finished)
            assertEquals(1,repository.habits.value.size)
            val id=repository.habits.value.single().id
            val today=LocalDate.now().toString()
            repository.toggle(id,today)
            val restored=LocalHabitRepository(context,storage)
            assertTrue(restored.profile.value.finished)
            assertEquals(setOf(today),restored.habits.value.single().completedDates)
            restored.toggle(id,today)
            assertTrue(LocalHabitRepository(context,storage).habits.value.single().completedDates.isEmpty())
        } finally { context.getSharedPreferences(storage,0).edit().clear().commit() }
    }
    @Test fun freeHabitsHaveNoQuotaAndFutureCheckInIsRejected() = runBlocking {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val storage="habit_test_${UUID.randomUUID()}"
        try {
            val repository=LocalHabitRepository(context,storage)
            repeat(12) { repository.addHabit("Habit $it",0) }
            assertEquals(12,repository.habits.value.size)
            try {
                repository.toggle(repository.habits.value.first().id,LocalDate.now().plusDays(1).toString())
                fail("Future dates must not be completed")
            } catch(_:IllegalArgumentException) { }
            assertTrue(repository.habits.value.all { it.completedDates.isEmpty() })
        } finally { context.getSharedPreferences(storage,0).edit().clear().commit() }
    }
    @Test fun deletePersistsAndKeepsOtherHabitHistoryAndProfile() = runBlocking {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val storage="habit_delete_${UUID.randomUUID()}"
        try {
            var scheduled=0
            val repo=LocalHabitRepository(context,storage,{scheduled++})
            repo.finishSetup("Keep this habit",0)
            val day=LocalDate.now().toString()
            val keep=repo.habits.value.single().id
            repo.toggle(keep,day)
            repo.saveNote(keep,day,com.example.base.domain.habit.HabitNote("Keep this note",2))
            repo.addHabit("Delete this habit",0)
            val remove=repo.habits.value.last().id
            val expected=repo.habits.value.first()
            val profile=repo.profile.value
            val count=scheduled
            repo.deleteHabit(remove)
            assertEquals(count+1,scheduled)
            val restored=LocalHabitRepository(context,storage)
            assertEquals(listOf(expected),restored.habits.value)
            assertEquals(profile,restored.profile.value)
        } finally { context.getSharedPreferences(storage,0).edit().clear().commit() }
    }
}
