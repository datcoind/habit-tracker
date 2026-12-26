package com.example.base.habit

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import com.example.base.R
import com.example.base.ui.activities.MainActivity
import org.junit.Test

/** Run on a fresh test installation; does not clear existing user data. */
class HabitSetupNavigationTest {
    @Test
    fun completeFirstRoutineAndRecreateHome() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.next)).perform(click())
            awaitTitle(R.string.habit_wake_title)
            onView(withId(R.id.next)).perform(click())
            awaitTitle(R.string.habit_sleep_title)
            onView(withId(R.id.next)).perform(click())
            awaitTitle(R.string.habit_target_title)
            onView(withId(R.id.next)).perform(click())
            awaitTitle(R.string.habit_habit_title)
            onView(withId(R.id.custom)).perform(replaceText("Read a book"))
            onView(withId(R.id.next)).perform(click())
            awaitTitle(R.string.habit_goal_title)
            onView(withId(R.id.next)).perform(click())
            awaitTitle(R.string.habit_result_title)
            onView(withId(R.id.next)).perform(click())
            awaitTitle(R.string.habit_today)
            onView(withText("Read a book")).check(matches(isDisplayed()))
            scenario.recreate()
            awaitTitle(R.string.habit_today)
            onView(withText("Read a book")).check(matches(isDisplayed()))
        }
    }

    private fun awaitTitle(text: Int) {
        val until = System.currentTimeMillis() + 8000
        var last: Throwable? = null
        while (System.currentTimeMillis() < until) {
            try {
                onView(withId(R.id.title)).check(matches(withText(text)))
                return
            } catch (e: AssertionError) {
                last = e
            } catch (e: androidx.test.espresso.NoMatchingViewException) {
                last = e
            }
            Thread.sleep(100)
        }
        throw AssertionError("Expected screen title $text", last)
    }
}
