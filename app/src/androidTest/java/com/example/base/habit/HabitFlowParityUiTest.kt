package com.example.base.habit

import android.graphics.Bitmap
import android.os.Bundle
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.*
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.*
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.R
import com.example.base.data.habit.LocalHabitRepository
import com.example.base.domain.habit.*
import com.example.base.ui.activities.MainActivity
import com.example.base.ui.fragments.habit.tutorial.HabitTutorialViewModel
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matchers.allOf
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import org.koin.core.context.GlobalContext

class HabitFlowParityUiTest {
    private val instrumentation
        get() = InstrumentationRegistry.getInstrumentation()

    private val context
        get() = instrumentation.targetContext

    private fun capture(name: String) {
        val dir = java.io.File(context.getExternalFilesDir(null), "flow-audit").apply { mkdirs() }
        java.io.File(dir, "$name.png").outputStream().use {
            instrumentation.uiAutomation
                .takeScreenshot()
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun navigate(s: ActivityScenario<MainActivity>, dest: Int, args: Bundle? = null) {
        s.onActivity { a ->
            (a.supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment)
                .navController
                .navigate(dest, args)
        }
    }

    private fun awaitText(text: Int) {
        val until = System.currentTimeMillis() + 10000
        var last: Throwable? = null
        while (System.currentTimeMillis() < until) {
            try {
                onView(withText(text)).check(matches(isDisplayed()))
                return
            } catch (e: androidx.test.espresso.NoMatchingViewException) {
                last = e
            } catch (e: AssertionError) {
                last = e
            }
            Thread.sleep(100)
        }
        throw AssertionError("Missing text $text", last)
    }

    private fun removeTestHabit(id: String) {
        val prefs = context.getSharedPreferences("habit_local_v1", 0)
        val a = JSONArray(prefs.getString("habits", "[]"))
        val keep = JSONArray()
        repeat(a.length()) { i ->
            val h = a.getJSONObject(i)
            if (h.getString("id") != id) keep.put(h)
        }
        check(prefs.edit().putString("habits", keep.toString()).commit())
        GlobalContext.get().get<LocalHabitRepository>().reload()
    }

    @Test
    fun todayBodyOpensStatisticsAndMoreDependsOnStatus(): Unit = runBlocking {
        val repo = GlobalContext.get().get<LocalHabitRepository>()
        val id = "flow_test_${UUID.randomUUID()}"
        val name = "Flow Test Habit"
        val day = LocalDate.now().toString()
        try {
            repo.saveHabit(
                Habit(id, name, created = day, goalType = HabitGoal.REPETITIONS, goal = 8)
            )
            ActivityScenario.launch(MainActivity::class.java).use { s ->
                navigate(s, R.id.habitHomeFragment)
                onView(allOf(withId(R.id.more), hasSibling(hasDescendant(withText(name)))))
                    .perform(click())
                onView(withText(R.string.ch_take_off)).check(matches(isDisplayed()))
                onView(withText(R.string.ch_note)).check(doesNotExist())
                capture("today-more-pending")
                androidx.test.espresso.Espresso.pressBack()
                onView(withText(name)).perform(click())
                onView(withId(R.id.tags)).check(matches(isDisplayed()))
                capture("habit-statistics")
                androidx.test.espresso.Espresso.pressBack()
                onView(allOf(withId(R.id.check), hasSibling(hasDescendant(withText(name)))))
                    .perform(click())
                onView(allOf(withId(R.id.recordPanel), isDisplayed())).check(matches(isDisplayed()))
                capture("today-inline-record")
                onView(allOf(withId(R.id.recordFinishAll), isDisplayed())).perform(click())
                // Other existing habits ensure this normally does not show a perfect-day alert.
                val deadline = System.currentTimeMillis() + 5000
                while (
                    day !in repo.habits.value.first { it.id == id }.completedDates &&
                        System.currentTimeMillis() < deadline
                ) Thread.sleep(50)
                assertTrue(day in repo.habits.value.first { it.id == id }.completedDates)
            }
        } finally {
            removeTestHabit(id)
        }
    }

    @Test
    fun introAndTutorialRunOnceAndRestoreTheirState(): Unit = runBlocking {
        val repo = GlobalContext.get().get<LocalHabitRepository>()
        val original = repo.profile.value
        val tutorialPrefs = context.getSharedPreferences("habit_tutorial_v1", 0)
        val oldStep = tutorialPrefs.getInt("step", -1)
        val name = "Flow Intro ${UUID.randomUUID()}"
        var created: String? = null
        try {
            repo.updateProfile(original.copy(finished = false, firstHabit = "", goal = 0))
            ActivityScenario.launch(MainActivity::class.java).use { s ->
                awaitText(R.string.habit_wake_title)
                capture("intro-wake")
                onView(withId(R.id.next)).perform(click())
                awaitText(R.string.habit_sleep_title)
                capture("intro-sleep")
                onView(withId(R.id.next)).perform(click())
                awaitText(R.string.habit_target_title)
                capture("intro-target")
                onView(withId(R.id.next)).perform(click())
                awaitText(R.string.habit_habit_title)
                capture("intro-first-habit")
                onView(withId(R.id.custom)).perform(replaceText(name))
                onView(withId(R.id.next)).perform(click())
                awaitText(R.string.habit_result_3)
                capture("intro-result")
                onView(withId(R.id.next)).perform(click())
                awaitText(R.string.flow_tutorial_habit)
                created = repo.habits.value.firstOrNull { it.name == name }?.id
                assertNotNull(created)
                val saved = repo.habits.value.first { it.id == created }
                assertEquals(39, saved.icon)
                assertEquals(HabitGoal.OFF, saved.goalType)
                assertTrue(saved.completedDates.isEmpty())
                capture("tutorial-habit")
                onView(withText(R.string.flow_tutorial_habit)).perform(click())
                awaitText(R.string.flow_tutorial_check)
                capture("tutorial-check")
                s.recreate()
                awaitText(R.string.flow_tutorial_check)
                onView(withText(R.string.flow_tutorial_check)).perform(click())
                awaitText(R.string.flow_tutorial_more)
                capture("tutorial-more")
                onView(withText(R.string.flow_tutorial_more)).perform(click())
                awaitText(R.string.flow_tutorial_undo)
                capture("tutorial-undo")
                onView(withText(R.string.flow_tutorial_skip)).perform(click())
                s.recreate()
                onView(withText(R.string.flow_tutorial_habit)).check(doesNotExist())
            }
        } finally {
            created?.let(::removeTestHabit)
            repo.habits.value.firstOrNull { it.name == name }?.id?.let(::removeTestHabit)
            repo.updateProfile(original)
            val tutorial = GlobalContext.get().get<HabitTutorialRepository>()
            if (oldStep < 0) tutorial.finish()
            else {
                tutorial.begin()
                repeat(oldStep) { tutorial.advance() }
            }
        }
    }

    @Test
    fun journeyItemOpensIntroductionBeforeJoining() {
        ActivityScenario.launch(MainActivity::class.java).use { s ->
            navigate(s, R.id.habitJourneyFragment)
            onView(withText("Walk everyday for health")).perform(click())
            awaitText(R.string.flow_key_results)
            onView(withText(R.string.flow_more_expect)).check(matches(isDisplayed()))
            capture("journey-introduction")
            s.recreate()
            awaitText(R.string.flow_key_results)
            onView(withId(R.id.join)).check(matches(isDisplayed()))
        }
    }

    @Test
    fun journeyJoinShowsThirtyDaysAndCanQuit(): Unit = runBlocking {
        val repo = GlobalContext.get().get<JourneyRepository>()
        val journey =
            repo.catalog().first { j -> repo.progress.value.none { it.journeyId == j.id } }
        try {
            ActivityScenario.launch(MainActivity::class.java).use { s ->
                navigate(
                    s,
                    R.id.journeyIntroFragment,
                    Bundle().apply { putInt("journeyId", journey.id) },
                )
                awaitText(R.string.flow_key_results)
                onView(withId(R.id.join)).perform(click())
                val deadline = System.currentTimeMillis() + 6000
                while (
                    repo.progress.value.none { it.journeyId == journey.id } &&
                        System.currentTimeMillis() < deadline
                ) Thread.sleep(50)
                onView(withId(R.id.details)).check(matches(isDisplayed()))
                capture("journey-joined-days")
                s.onActivity { a ->
                    assertEquals(
                        30,
                        a.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.tasks)
                            .adapter!!
                            .itemCount,
                    )
                }
                onView(withId(R.id.details)).perform(click())
                awaitText(R.string.flow_key_results)
                androidx.test.espresso.Espresso.pressBack()
                onView(withId(R.id.more)).perform(click())
                onView(withText(R.string.ref_quit)).perform(click())
                onView(withText(android.R.string.ok)).perform(click())
            }
        } finally {
            repo.quit(journey.id)
        }
    }
}
