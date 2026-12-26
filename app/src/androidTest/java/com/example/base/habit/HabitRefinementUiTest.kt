package com.example.base.ui.fragments.habit

import android.graphics.Bitmap
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.NavHostFragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.*
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.*
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.platform.app.InstrumentationRegistry
import androidx.viewpager2.widget.ViewPager2
import com.example.base.R
import com.example.base.data.habit.LocalHabitRepository
import com.example.base.domain.habit.*
import com.example.base.ui.activities.MainActivity
import com.example.base.ui.fragments.habit.editor.HabitEditorViewModel
import com.example.base.ui.fragments.habit.shared.layout.dp
import com.google.android.material.chip.ChipGroup
import com.google.android.material.tabs.TabLayout
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matchers.allOf
import org.junit.Assert.*
import org.junit.Test
import org.koin.core.context.GlobalContext

class HabitRefinementUiTest {
    private val instrumentation
        get() = InstrumentationRegistry.getInstrumentation()

    private val context
        get() = instrumentation.targetContext

    private fun capture(name: String) {
        val dir = java.io.File(context.getExternalFilesDir(null), "refinement").apply { mkdirs() }
        java.io.File(dir, "$name.png").outputStream().use {
            instrumentation.uiAutomation
                .takeScreenshot()
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun settle() {
        Thread.sleep(550)
        instrumentation.waitForIdleSync()
    }

    private fun navigate(s: ActivityScenario<MainActivity>, dest: Int, args: Bundle? = null) {
        s.onActivity { a ->
            (a.supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment)
                .navController
                .navigate(dest, args)
            a.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        settle()
    }

    @Test
    fun weekSwipeKeepsSelectedDateAndDetailCalendarReturnsToIt(): Unit = runBlocking {
        val repo = GlobalContext.get().get<LocalHabitRepository>()
        val id = "refinement_${UUID.randomUUID()}"
        val day = LocalDate.now()
        val name = "Refinement calendar habit"
        try {
            repo.saveHabit(Habit(id, name, created = day.minusDays(3).toString()))
            ActivityScenario.launch(MainActivity::class.java).use { s ->
                navigate(s, R.id.habitHomeFragment)
                onView(allOf(withId(R.id.check), hasSibling(hasDescendant(withText(name)))))
                    .check { view, _ ->
                        val check = view as androidx.appcompat.widget.AppCompatCheckBox
                        val circle =
                            (check.buttonDrawable as? android.graphics.drawable.InsetDrawable)
                                ?.drawable ?: check.buttonDrawable!!
                        assertTrue(
                            circle.intrinsicWidth in check.context.dp(20)..check.context.dp(28)
                        )
                        assertEquals(circle.intrinsicWidth, circle.intrinsicHeight)
                        assertTrue(check.width > circle.intrinsicWidth)
                        assertNull(check.buttonTintList)
                        assertFalse(check.isChecked)
                    }
                repo.toggle(id, day.toString())
                settle()
                capture("today-circle-finished")
                onView(allOf(withId(R.id.check), hasSibling(hasDescendant(withText(name)))))
                    .check(matches(isChecked()))
                repo.toggle(id, day.toString())
                settle()
                var selected = ""
                var page = 0
                s.onActivity { a ->
                    selected = a.findViewById<TextView>(R.id.date).text.toString()
                    page = a.findViewById<ViewPager2>(R.id.week).currentItem
                    val chips = a.findViewById<ChipGroup>(R.id.filters)
                    assertEquals(
                        listOf(
                                R.string.habit_all,
                                R.string.habit_morning,
                                R.string.habit_afternoon,
                                R.string.habit_evening,
                            )
                            .map(context::getString),
                        (0..3).map { (chips.getChildAt(it) as TextView).text.toString() },
                    )
                }
                onView(withId(R.id.week)).perform(swipeLeft())
                val settled = System.currentTimeMillis() + 5000
                var actual = page
                while (actual == page && System.currentTimeMillis() < settled) {
                    Thread.sleep(100)
                    s.onActivity { a -> actual = a.findViewById<ViewPager2>(R.id.week).currentItem }
                }
                s.onActivity { a ->
                    assertEquals(page + 1, a.findViewById<ViewPager2>(R.id.week).currentItem)
                    assertEquals(selected, a.findViewById<TextView>(R.id.date).text.toString())
                }
                capture("today-week-browsed")
                onView(withId(R.id.backToToday)).perform(click())
                settle()
                onView(withText(name)).perform(click())
                settle()
                onView(withId(R.id.dayPartTag)).check(matches(isDisplayed()))
                onView(withId(R.id.repeatTag)).check(matches(isDisplayed()))
                capture("detail-tags-stats")
                onView(withId(R.id.statsScroll)).perform(swipeLeft())
                capture("detail-stats-scrolled")
                val target = day.minusDays(1)
                onView(withContentDescription(target.toString())).perform(scrollTo(), click())
                onView(withId(R.id.week)).check(matches(isDisplayed()))
                s.onActivity { a ->
                    assertEquals(
                        target.format(
                            java.time.format.DateTimeFormatter.ofPattern(
                                "d MMM",
                                java.util.Locale.getDefault(),
                            )
                        ),
                        a.findViewById<TextView>(R.id.date).text.toString(),
                    )
                }
                assertTrue(repo.habits.value.first { it.id == id }.completedDates.isEmpty())
            }
        } finally {
            repo.deleteHabit(id)
        }
    }

    @Test
    fun iconSheetStagesSelectionUntilSaveAndRestoresIt() {
        ActivityScenario.launch(MainActivity::class.java).use { s ->
            navigate(s, R.id.habitEditFragment)
            s.onActivity { a ->
                ViewModelProvider(a)[HabitEditorViewModel::class.java].newHabit(HabitType.REGULAR)
            }
            capture("edit-default")
            onView(withId(R.id.chooseIcon)).perform(click())
            settle()
            onView(withId(R.id.tabs)).check { view, _ ->
                assertEquals(9, (view as TabLayout).tabCount)
            }
            onView(withContentDescription(context.getString(R.string.ch_choose_icon) + " 40"))
                .perform(click())
            settle()
            s.onActivity { a ->
                assertEquals(
                    39,
                    ViewModelProvider(a)[HabitEditorViewModel::class.java].draft.value!!.icon,
                )
            }
            capture("choose-icon-selected")
            onView(withId(R.id.cancel)).perform(click())
            settle()
            onView(withId(R.id.chooseIcon)).perform(click())
            settle()
            onView(withContentDescription(context.getString(R.string.ch_choose_icon) + " 40"))
                .perform(click())
            settle()
            s.recreate()
            settle()
            onView(allOf(withId(R.id.save), isDisplayed())).perform(click())
            settle()
            s.onActivity { a ->
                assertEquals(
                    40,
                    ViewModelProvider(a)[HabitEditorViewModel::class.java].draft.value!!.icon,
                )
            }
            capture("edit-icon-saved")
            onView(withId(R.id.chooseColor)).perform(click())
            settle()
            onView(withContentDescription(context.getString(R.string.ch_choose_color) + " 3"))
                .perform(click())
            settle()
            s.onActivity { a ->
                assertEquals(
                    0,
                    ViewModelProvider(a)[HabitEditorViewModel::class.java].draft.value!!.color,
                )
            }
            capture("choose-color-selected")
            onView(withId(R.id.cancel)).perform(click())
            settle()
            s.onActivity { a ->
                assertEquals(
                    0,
                    ViewModelProvider(a)[HabitEditorViewModel::class.java].draft.value!!.color,
                )
            }
        }
    }

    @Test
    fun deleteRequiresConfirmationAndRemovesOnlySelectedHabit(): Unit = runBlocking {
        val repo = GlobalContext.get().get<LocalHabitRepository>()
        val id = "refinement_${UUID.randomUUID()}"
        val day = LocalDate.now().toString()
        val before = repo.habits.value
        try {
            repo.saveHabit(Habit(id, "Refinement delete habit", created = day))
            ActivityScenario.launch(MainActivity::class.java).use { s ->
                navigate(s, R.id.habitHomeFragment)
                onView(withText("Refinement delete habit")).perform(click())
                settle()
                onView(withId(R.id.more)).perform(click())
                settle()
                capture("detail-more")
                onView(withText(R.string.ri_pause_archive)).check(matches(isDisplayed()))
                onView(withText(R.string.ref_delete)).perform(click())
                settle()
                onView(withText(R.string.habit_cancel)).perform(click())
                settle()
                assertTrue(repo.habits.value.any { it.id == id })
                onView(withId(R.id.more)).perform(click())
                settle()
                onView(withText(R.string.ref_delete)).perform(click())
                settle()
                capture("delete-confirmation")
                onView(withText(R.string.ref_delete)).perform(click())
                settle()
                val end = System.currentTimeMillis() + 5000
                while (
                    repo.habits.value.any { it.id == id } && System.currentTimeMillis() < end
                ) Thread.sleep(50)
                assertEquals(before, repo.habits.value)
                onView(withId(R.id.week)).check(matches(isDisplayed()))
            }
        } finally {
            repo.deleteHabit(id)
        }
    }
}
