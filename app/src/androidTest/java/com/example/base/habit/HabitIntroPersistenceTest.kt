package com.example.base.habit

import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.data.habit.LocalHabitRepository
import com.example.base.domain.habit.HabitProfile
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class HabitIntroPersistenceTest {
    @Test
    fun multiTargetsAndPresetIdentitySurviveReloadWithoutCreatingHabits() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "intro_targets_${UUID.randomUUID()}"
        try {
            val repo = LocalHabitRepository(context, key)
            val profile =
                HabitProfile(
                    target = 3,
                    targets = listOf(3, 0, 5),
                    firstHabit = "Workout",
                    firstHabitPresetId = 10020,
                    goal = 25,
                )
            repo.updateProfile(profile)
            val restored = LocalHabitRepository(context, key)
            assertEquals(profile, restored.profile.value)
            assertEquals(listOf(3, 0, 5), restored.profile.value.selectedTargets)
            assertTrue(restored.habits.value.isEmpty())
        } finally {
            context.getSharedPreferences(key, 0).edit().clear().commit()
        }
    }

    @Test
    fun legacyProfileReadsItsSingleTargetWithoutDataLoss() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val key = "intro_legacy_${UUID.randomUUID()}"
        try {
            val prefs = context.getSharedPreferences(key, 0)
            val json =
                """{"wake":450,"sleep":1410,"target":4,"firstHabit":"Read","goal":15,"finished":true}"""
            check(prefs.edit().putString("profile", json).commit())
            val profile = LocalHabitRepository(context, key).profile.value
            assertEquals(listOf(4), profile.selectedTargets)
            assertEquals("Read", profile.firstHabit)
            assertTrue(profile.finished)
            assertEquals(450, profile.wake)
            assertEquals(1410, profile.sleep)
            assertEquals(json, prefs.getString("profile", null))
        } finally {
            context.getSharedPreferences(key, 0).edit().clear().commit()
        }
    }
}
