package com.example.base.ui.fragments.habit

import android.os.Bundle
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.R
import com.example.base.data.habit.LocalHabitRepository
import com.example.base.domain.habit.*
import com.example.base.ui.activities.MainActivity
import com.example.base.ui.fragments.habit.catalog.HabitPresetCatalog
import com.example.base.ui.fragments.habit.editor.HabitEditorViewModel
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import org.koin.core.context.GlobalContext

class HabitDuplicateUiTest {
    @Test
    fun catalogueMarksSelectedDayAndOpensExistingWithoutCreatingAnother(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repo = GlobalContext.get().get<LocalHabitRepository>()
        // Choose a preset unused by the user; never modify a user-owned habit.
        val preset =
            HabitPresetCatalog.presets.first {
                repo.habits.value.existingHabit(context.getString(it.name)) == null
            }
        val name = context.getString(preset.name)
        val category = HabitPresetCatalog.categories.first { preset.id in it.presets }
        val id = "duplicate_ui_${UUID.randomUUID()}"
        val today = LocalDate.now()
        val count = repo.habits.value.size
        try {
            repo.saveHabit(
                Habit(
                    id,
                    name,
                    created = today.toString(),
                    days = 1 shl (today.dayOfWeek.value - 1),
                )
            )
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                for (day in listOf(today, today.plusDays(1))) {
                    scenario.onActivity { activity ->
                        val host =
                            activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
                                as NavHostFragment
                        host.navController.navigate(
                            R.id.habitPresetsFragment,
                            Bundle().apply {
                                putInt("category", category.id)
                                putString("selectedDate", day.toString())
                            },
                        )
                        activity
                            .findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.list)
                            .scrollToPosition(category.presets.indexOf(preset.id))
                    }
                    onView(withText(name)).check(matches(isDisplayed()))
                    onView(
                            withText(
                                if (day == today) "Already added for this day"
                                else "Already added · Not scheduled for this day"
                            )
                        )
                        .check(matches(isDisplayed()))
                }
                onView(withText(name)).perform(click())
                onView(withText(R.string.ch_duplicate_edit)).perform(click())
                scenario.onActivity { activity ->
                    assertEquals(
                        id,
                        androidx.lifecycle
                            .ViewModelProvider(activity)[HabitEditorViewModel::class.java]
                            .draft
                            .value
                            ?.id,
                    )
                }
                assertEquals(count + 1, repo.habits.value.size)
                assertEquals(
                    1,
                    repo.habits.value.count { it.name.habitNameKey() == name.habitNameKey() },
                )
            }
        } finally {
            val prefs = context.getSharedPreferences("habit_local_v1", 0)
            val list = JSONArray(prefs.getString("habits", "[]"))
            val kept = JSONArray()
            repeat(list.length()) { i ->
                val h = list.getJSONObject(i)
                if (h.getString("id") != id) kept.put(h)
            }
            check(prefs.edit().putString("habits", kept.toString()).commit())
            repo.reload()
        }
    }
}
