package com.example.base.ui.fragments.habit

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Bundle
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.navigation.fragment.NavHostFragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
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
import com.example.base.ui.fragments.habit.catalog.HabitPresetCatalog
import com.example.base.ui.fragments.habit.onboarding.HabitGuideCatalog
import com.example.base.ui.fragments.habit.onboarding.HabitGuideHabitAdapter
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matchers.allOf
import org.junit.Assert.*
import org.junit.Test
import org.koin.core.context.GlobalContext

class HabitIntroUiTest {
    private val instrumentation
        get() = InstrumentationRegistry.getInstrumentation()

    private val context
        get() = instrumentation.targetContext

    private fun settle() {
        Thread.sleep(500)
        instrumentation.waitForIdleSync()
    }

    private fun navigate(
        s: ActivityScenario<MainActivity>,
        destination: Int,
        args: Bundle? = null,
    ) {
        s.onActivity { a ->
            a.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            (a.supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment)
                .navController
                .navigate(destination, args)
        }
        settle()
    }

    private fun capture(name: String) {
        val dir =
            java.io.File(context.getExternalFilesDir(null), "intro-refinement").apply { mkdirs() }
        java.io.File(dir, "$name.png").outputStream().use {
            instrumentation.uiAutomation
                .takeScreenshot()
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun await(text: Int) {
        val end = System.currentTimeMillis() + 9000
        var last: Throwable? = null
        while (System.currentTimeMillis() < end) {
            try {
                onView(withText(text)).check(matches(isDisplayed()))
                return
            } catch (e: AssertionError) {
                last = e
            } catch (e: androidx.test.espresso.NoMatchingViewException) {
                last = e
            }
            Thread.sleep(100)
        }
        throw AssertionError("Missing $text", last)
    }

    @Test
    fun targetsAreMultiSelectAndOnlyHabitListScrolls(): Unit = runBlocking {
        val repo = GlobalContext.get().get<LocalHabitRepository>()
        val original = repo.profile.value
        val habits = repo.habits.value
        try {
            repo.updateProfile(
                original.copy(
                    target = 0,
                    targets = listOf(0),
                    firstHabit = "",
                    firstHabitPresetId = null,
                    goal = 0,
                )
            )
            ActivityScenario.launch(MainActivity::class.java).use { s ->
                navigate(s, R.id.targetFragment)
                onView(withContentDescription(R.string.habit_target_pressure)).perform(click())
                settle()
                onView(withContentDescription(R.string.habit_target_health))
                    .check(matches(isSelected()))
                onView(withContentDescription(R.string.habit_target_pressure))
                    .check(matches(isSelected()))
                capture("targets-multi")
                onView(withContentDescription(R.string.habit_target_health)).perform(click())
                settle()
                onView(withContentDescription(R.string.habit_target_pressure)).perform(click())
                settle()
                onView(withContentDescription(R.string.habit_target_pressure))
                    .check(matches(isSelected()))
                onView(withContentDescription(R.string.habit_target_health)).perform(click())
                settle()
                s.recreate()
                settle()
                onView(withContentDescription(R.string.habit_target_health))
                    .check(matches(isSelected()))
                onView(withContentDescription(R.string.habit_target_pressure))
                    .check(matches(isSelected()))
                onView(withId(R.id.next)).perform(click())
                settle()
                await(R.string.habit_habit_title)
                assertEquals(listOf(1, 0), repo.profile.value.selectedTargets)
                assertEquals(1, repo.profile.value.target)
                (0..5).forEach { assertEquals(8, HabitGuideCatalog.suggestions(it).size) }
                val composer = Rect()
                val heading = Rect()
                s.onActivity { a ->
                    a.findViewById<android.view.View>(R.id.customArea)
                        .getGlobalVisibleRect(composer)
                    a.findViewById<android.view.View>(R.id.heading).getGlobalVisibleRect(heading)
                    val adapter =
                        a.findViewById<RecyclerView>(R.id.firstHabitList).adapter
                            as HabitGuideHabitAdapter
                    assertEquals(8, adapter.itemCount)
                    assertEquals(10026, adapter.currentList.first().preset.id)
                }
                capture("first-habit-fixed")
                onView(withId(R.id.firstHabitList)).perform(swipeUp())
                settle()
                capture("first-habit-list-scrolled")
                s.onActivity { a ->
                    val after = Rect()
                    a.findViewById<android.view.View>(R.id.customArea).getGlobalVisibleRect(after)
                    assertEquals(composer, after)
                    a.findViewById<android.view.View>(R.id.heading).getGlobalVisibleRect(after)
                    assertEquals(heading, after)
                    assertTrue(
                        (a.findViewById<RecyclerView>(R.id.firstHabitList).layoutManager
                                as LinearLayoutManager)
                            .findFirstVisibleItemPosition() > 0
                    )
                }
                val name = "Intro draft ${UUID.randomUUID()}"
                onView(withId(R.id.custom)).perform(click(), replaceText(name))
                androidx.test.espresso.Espresso.closeSoftKeyboard()
                settle()
                s.recreate()
                settle()
                onView(withId(R.id.custom)).check(matches(withText(name)))
                onView(withId(R.id.next)).perform(click())
                settle()
                await(R.string.habit_result_3)
                capture("result")
                assertEquals(habits, repo.habits.value)
                assertEquals(name, repo.profile.value.firstHabit)
                assertNull(repo.profile.value.firstHabitPresetId)
                assertEquals(0, repo.profile.value.goal)
            }
        } finally {
            repo.updateProfile(original)
        }
    }

    @Test
    fun presetSelectionSurvivesRecreationAndKeepsItsGoalRoute(): Unit = runBlocking {
        val repo = GlobalContext.get().get<LocalHabitRepository>()
        val original = repo.profile.value
        val habits = repo.habits.value
        try {
            repo.updateProfile(
                original.copy(
                    target = 0,
                    targets = listOf(0),
                    firstHabit = "",
                    firstHabitPresetId = null,
                    goal = 0,
                )
            )
            ActivityScenario.launch(MainActivity::class.java).use { s ->
                navigate(s, R.id.firstHabitFragment)
                val water = HabitPresetCatalog.byId.getValue(10013)
                onView(withText(water.name)).perform(click())
                settle()
                s.recreate()
                settle()
                onView(withId(R.id.custom)).check(matches(withText("")))
                s.onActivity { a ->
                    val adapter =
                        a.findViewById<RecyclerView>(R.id.firstHabitList).adapter
                            as HabitGuideHabitAdapter
                    assertTrue(adapter.currentList.first { it.preset.id == 10013 }.selected)
                }
                onView(withId(R.id.next)).perform(click())
                settle()
                await(R.string.habit_result_3)
                assertEquals(10013, repo.profile.value.firstHabitPresetId)
                assertEquals(habits, repo.habits.value)
                androidx.test.espresso.Espresso.pressBack()
                settle()
                val workout = HabitPresetCatalog.byId.getValue(10020)
                onView(withText(workout.name)).perform(click())
                settle()
                onView(withId(R.id.next)).perform(click())
                settle()
                await(R.string.habit_goal_title)
                capture("preset-time-goal")
                assertEquals(10020, repo.profile.value.firstHabitPresetId)
            }
        } finally {
            repo.updateProfile(original)
        }
    }

    @Test
    fun undoTutorialUsesMenuSizedIconsAndDoesNotChangeHistory(): Unit = runBlocking {
        val repo = GlobalContext.get().get<LocalHabitRepository>()
        val tutorial = GlobalContext.get().get<HabitTutorialRepository>()
        val old = tutorial.step.value
        val id = "intro_undo_${UUID.randomUUID()}"
        try {
            repo.saveHabit(Habit(id, "Intro undo preview", created = LocalDate.now().toString()))
            val before = repo.habits.value
            tutorial.begin()
            repeat(3) { tutorial.advance() }
            ActivityScenario.launch(MainActivity::class.java).use { s ->
                navigate(s, R.id.habitHomeFragment)
                await(R.string.flow_tutorial_undo)
                capture("undo-menu")
                val undo =
                    context.getString(R.string.ch_undo).uppercase(java.util.Locale.getDefault())
                onView(withText(undo)).check { view, _ ->
                    val row = view as TextView
                    assertTrue(row.compoundDrawablesRelative[0]!!.bounds.width() <= row.height / 2)
                }
                s.recreate()
                settle()
                await(R.string.flow_tutorial_undo)
                onView(withText(undo)).perform(click())
                settle()
                assertEquals(-1, tutorial.step.value)
                assertEquals(before, repo.habits.value)
            }
        } finally {
            repo.deleteHabit(id)
            if (old < 0) tutorial.finish()
            else {
                tutorial.begin()
                repeat(old) { tutorial.advance() }
            }
        }
    }
}
