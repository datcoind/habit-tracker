package com.example.base.habit

import android.os.Bundle
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.R
import com.example.base.data.habit.LocalHabitRepository
import com.example.base.domain.habit.Habit
import com.example.base.ui.activities.MainActivity
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matchers.allOf
import org.json.JSONArray
import org.junit.Test
import org.koin.core.context.GlobalContext

class HabitMissedUiTest {
    @Test
    fun pastDaysShowMissedButTodayAndTomorrowHaveNoStatus(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = GlobalContext.get().get<LocalHabitRepository>()
        val id = "timezone_ui_test_${UUID.randomUUID()}"
        val today = LocalDate.now()
        val start = today.minusDays(2).toString()
        try {
            repository.saveHabit(Habit(id, "Timezone missed test", created = start))
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                for (day in
                    listOf(today.minusDays(2), today.minusDays(1), today, today.plusDays(1))) {
                    scenario.onActivity { activity ->
                        val host =
                            activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
                                as NavHostFragment
                        host.navController.navigate(
                            R.id.habitHomeFragment,
                            Bundle().apply { putString("selectedDate", day.toString()) },
                        )
                    }
                    onView(withText("Timezone missed test")).check(matches(isDisplayed()))
                    val status =
                        onView(
                            allOf(withId(R.id.goal), hasSibling(withText("Timezone missed test")))
                        )
                    if (day.isBefore(today)) status.check(matches(withText("Missed")))
                    else status.check(matches(withEffectiveVisibility(Visibility.GONE)))
                }
            }
        } finally {
            // Remove only the test-owned id; preserve every user habit and all other preferences.
            val prefs = context.getSharedPreferences("habit_local_v1", 0)
            val list = JSONArray(prefs.getString("habits", "[]"))
            val kept = JSONArray()
            repeat(list.length()) { i ->
                val h = list.getJSONObject(i)
                if (h.getString("id") != id) kept.put(h)
            }
            check(prefs.edit().putString("habits", kept.toString()).commit())
            repository.reload()
        }
    }
}
