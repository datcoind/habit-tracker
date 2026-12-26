package com.example.base.habit

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.*
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.*
import androidx.test.espresso.matcher.ViewMatchers.*
import com.example.base.R
import com.example.base.ui.activities.MainActivity
import org.junit.Test

/** Read-only smoke test; setup is completed manually before running on the real phone. */
class ReferenceNavigationSmokeTest {
    @Test
    fun journeysHistoryAndMeKeepTheirOwnNavigation() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            onView(withId(R.id.habit_tab_journey)).perform(click())
            awaitText(R.string.ref_recommended)
            onView(withText("Walk everyday for health")).perform(click())
            onView(withId(R.id.coverTitle)).check(matches(isDisplayed()))
            onView(withId(R.id.join)).check(matches(isDisplayed()))
            pressBack()
            onView(withId(R.id.habit_tab_history)).perform(click())
            onView(withText(R.string.ref_all_habits)).perform(click())
            onView(withText(R.string.ref_achievements)).perform(click())
            awaitText(R.string.ref_my_achievements)
            onView(withId(R.id.habit_tab_me)).perform(click())
            onView(withText(R.string.ref_general)).perform(click())
            onView(withText(R.string.ref_periods)).perform(click())
            awaitText(R.string.ref_end_day)
            pressBack()
            pressBack()
            onView(withText(R.string.ref_backup)).perform(click())
            awaitText(R.string.ref_backup_export)
            pressBack()
            scenario.recreate()
            awaitText(R.string.ref_general)
            onView(withText("GO PREMIUM")).check(doesNotExist())
        }
    }

    private fun awaitText(text: Int) {
        val end = System.currentTimeMillis() + 8000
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
        throw AssertionError("Expected screen text $text", last)
    }
}
