package com.example.base.habit

import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.data.habit.LocalHabitRepository
import com.example.base.domain.habit.*
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class HabitResetPersistenceTest {
    @Test
    fun resetPersistsOnlyChosenHabitAndReschedulesItsReminders(): Unit = runBlocking {
        val c = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "reset_${UUID.randomUUID()}"
        val time =
            object : HabitTimeSource {
                override fun now() =
                    HabitMoment(
                        Instant.parse("2026-12-25T10:00:00Z"),
                        ZoneId.of("Asia/Ho_Chi_Minh"),
                    )

                override val changes
                    get() = flow { emit(now()) }
            }
        var scheduled = 0
        try {
            val repo = LocalHabitRepository(c, key, { scheduled++ }, time)
            val chosen =
                Habit(
                    "a",
                    "Water",
                    created = "2026-12-20",
                    goalType = HabitGoal.REPETITIONS,
                    goal = 8,
                    reminder = 540,
                )
            val other =
                Habit("b", "Walk", created = "2026-12-20", completedDates = setOf("2026-12-24"))
            repo.saveHabit(chosen)
            repo.saveHabit(other)
            repo.recordProgress("a", "2026-12-24", 8)
            repo.saveNote("a", "2026-12-24", HabitNote("Note", 3))
            repo.skip("a", "2026-12-23")
            val before = scheduled
            val profile = repo.profile.value
            repo.resetHabit("a")
            val restored = LocalHabitRepository(c, key, time = time)
            assertEquals(
                chosen.restartedOn(time.now().date),
                restored.habits.value.first { it.id == "a" },
            )
            assertEquals(other, restored.habits.value.first { it.id == "b" })
            assertEquals(profile, restored.profile.value)
            assertEquals(before + 1, scheduled)
        } finally {
            c.getSharedPreferences(key, 0).edit().clear().commit()
        }
    }
}
