package com.example.base.habit

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.data.habit.*
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ReferenceJourneyDataTest {
    private fun isolatedContext(): Context {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val prefix = "reference_test_${UUID.randomUUID()}_"
        return object : ContextWrapper(base) {
            override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
                base.getSharedPreferences(prefix + name, mode)
        }
    }

    @Test
    fun completeLocalCatalogAndJourneyProgressSurviveRecreation() = runBlocking {
        val context = isolatedContext()
        try {
            val repo = LocalJourneyRepository(context)
            val catalog = repo.catalog()
            assertEquals(12, catalog.size)
            assertEquals(68, catalog.sumOf { it.tasks.size })
            assertTrue(catalog.all { it.keyResults.size == 4 && it.expectations.size >= 3 })
            assertTrue(
                catalog.all { it.image.startsWith("ref_img_journey_") && it.tasks.isNotEmpty() }
            )
            repo.join(1)
            repo.join(1)
            assertEquals(1, repo.progress.value.size)
            repo.toggle(1, 1, 0)
            assertTrue(LocalJourneyRepository(context).progress.value.single().isDone(1, 0))
            try {
                repo.toggle(1, 2, 0)
                fail("Future day cannot be completed")
            } catch (_: IllegalArgumentException) {}
            repo.restart(1)
            assertTrue(repo.progress.value.single().completed.isEmpty())
            repo.quit(1)
            assertTrue(repo.progress.value.isEmpty())
        } finally {
            context.getSharedPreferences("habit_journeys_v1", 0).edit().clear().commit()
        }
    }

    @Test
    fun backupRoundTripRestoresAllFeaturesAndRejectsInvalidInput() = runBlocking {
        val context = isolatedContext()
        try {
            val habits = LocalHabitRepository(context)
            val journeys = LocalJourneyRepository(context)
            val settings = LocalHabitSettingsRepository(context, habits, journeys, schedule = {})
            habits.finishSetup("Read", 10)
            habits.setArchived(habits.habits.value.single().id, true)
            journeys.join(3)
            journeys.toggle(3, 1, 0)
            settings.save(settings.settings.value.copy(firstDay = 1))
            val backup = settings.exportBackup()
            habits.addHabit("Extra", 0)
            journeys.quit(3)
            settings.restoreBackup(backup)
            assertEquals(1, habits.habits.value.size)
            assertNotNull(habits.habits.value.single().archivedAt)
            assertTrue(journeys.progress.value.single().isDone(1, 0))
            assertEquals(1, settings.settings.value.firstDay)
            val bad = org.json.JSONObject(backup).put("format", "other-app").toString()
            try {
                settings.restoreBackup(bad)
                fail("Invalid input must fail")
            } catch (_: IllegalArgumentException) {}
            assertEquals(1, habits.habits.value.size)
            assertEquals(1, journeys.progress.value.size)
        } finally {
            listOf("habit_local_v1", "habit_journeys_v1", "habit_settings_v1").forEach {
                context.getSharedPreferences(it, 0).edit().clear().commit()
            }
        }
    }
}
