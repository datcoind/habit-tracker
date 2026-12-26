package com.example.base.ui.fragments.habit

import android.graphics.Bitmap
import android.os.Bundle
import android.widget.NumberPicker
import androidx.core.os.bundleOf
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.NavHostFragment
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.*
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.platform.app.InstrumentationRegistry
import com.example.base.R
import com.example.base.data.habit.LocalHabitRepository
import com.example.base.domain.habit.*
import com.example.base.ui.activities.MainActivity
import com.example.base.ui.fragments.habit.editor.HabitEditorViewModel
import com.example.base.ui.fragments.habit.record.HabitNoteDialog
import com.example.base.ui.fragments.habit.record.HabitRecordDialog
import com.example.base.ui.fragments.habit.shared.dialog.HabitCelebrationDialog
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matchers.allOf
import org.junit.Assert.*
import org.junit.Test
import org.koin.core.context.GlobalContext

class HabitDialogUiTest {
    private val instrumentation
        get() = InstrumentationRegistry.getInstrumentation()

    private val c
        get() = instrumentation.targetContext

    @org.junit.Before
    fun removeAbandonedFixtures(): Unit = runBlocking {
        val repo = GlobalContext.get().get<LocalHabitRepository>()
        repo.habits.value
            .filter { it.id.startsWith("dialog_reset_") || it.id.startsWith("dialog_note_") }
            .forEach { repo.deleteHabit(it.id) }
    }

    private fun launch(): ActivityScenario<MainActivity> {
        instrumentation.uiAutomation
            .executeShellCommand(
                "am start -n com.example.base/com.example.base.ui.activities.MainActivity"
            )
            .use { android.os.ParcelFileDescriptor.AutoCloseInputStream(it).readBytes() }
        Thread.sleep(500)
        return ActivityScenario.launch(MainActivity::class.java)
    }

    private fun settle() {
        Thread.sleep(450)
        instrumentation.waitForIdleSync()
    }

    private fun host(a: MainActivity) =
        (a.supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment)
            .childFragmentManager
            .primaryNavigationFragment!!

    private fun go(s: ActivityScenario<MainActivity>, id: Int, args: Bundle? = null) {
        s.onActivity { a ->
            a.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            (a.supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment)
                .navController
                .navigate(id, args)
        }
        settle()
    }

    private fun capture(name: String) {
        val dir = java.io.File(c.getExternalFilesDir(null), "dialog-audit").apply { mkdirs() }
        java.io.File(dir, "$name.png").outputStream().use {
            instrumentation.uiAutomation
                .takeScreenshot()
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun pickerValue(s: ActivityScenario<MainActivity>, value: Int) {
        s.onActivity { a ->
            val picker = host(a).childFragmentManager.findFragmentByTag("habitPicker")!!
            (picker
                    .requireView()
                    .findViewById<android.widget.FrameLayout>(R.id.content)
                    .getChildAt(0) as NumberPicker)
                .value = value
        }
    }

    @Test
    fun resetRequiresConfirmationSurvivesRecreationAndLeavesOtherHabitsAlone(): Unit = runBlocking {
        val repo = GlobalContext.get().get<LocalHabitRepository>()
        val id = "dialog_reset_${UUID.randomUUID()}"
        val original = repo.habits.value
        val today = LocalDate.now()
        try {
            repo.saveHabit(
                Habit(
                    id,
                    "Dialog reset fixture",
                    created = today.minusDays(3).toString(),
                    icon = 59,
                    goalType = HabitGoal.REPETITIONS,
                    goal = 8,
                    completedDates = setOf(today.minusDays(1).toString()),
                    progress = mapOf(today.minusDays(1).toString() to 8),
                    notes = mapOf(today.minusDays(1).toString() to HabitNote("Test", 3)),
                )
            )
            launch().use { s ->
                go(s, R.id.habitDetailFragment, bundleOf("habitId" to id))
                onView(withId(R.id.more)).perform(click())
                settle()
                onView(withText(R.string.hd_reset)).check(matches(isDisplayed()))
                onView(withText(R.string.ri_pause_archive)).check(matches(isDisplayed()))
                onView(withText(R.string.ref_delete)).check(matches(isDisplayed()))
                capture("detail-menu-reset")
                onView(withText(R.string.hd_reset)).perform(click())
                settle()
                capture("reset-confirmation")
                onView(withId(R.id.cancel)).perform(click())
                settle()
                assertTrue(repo.habits.value.first { it.id == id }.completedDates.isNotEmpty())
                onView(withId(R.id.more)).perform(click())
                onView(withText(R.string.hd_reset)).perform(click())
                settle()
                s.recreate()
                settle()
                onView(withId(R.id.confirm)).perform(click())
                settle()
                val reset = repo.habits.value.first { it.id == id }
                assertEquals(today.toString(), reset.created)
                assertTrue(reset.completedDates.isEmpty())
                assertTrue(reset.notes.isEmpty())
                assertEquals(8, reset.goal)
                assertEquals(59, reset.icon)
                assertEquals(original, repo.habits.value.filterNot { it.id == id })
                capture("detail-after-reset")
                onView(withId(R.id.more)).perform(click())
                onView(withText(R.string.ri_pause_archive)).perform(click())
                settle()
                capture("archive-confirmation")
                onView(withId(R.id.cancel)).perform(click())
                settle()
                repo.recordProgress(id, today.toString(), 8)
                onView(withId(R.id.edit)).perform(click())
                settle()
                onView(withId(R.id.more)).perform(click())
                onView(withText(R.string.hd_reset)).perform(click())
                settle()
                capture("edit-reset-confirmation")
                onView(withId(R.id.confirm)).perform(click())
                settle()
                assertTrue(repo.habits.value.first { it.id == id }.completedDates.isEmpty())
                onView(withId(R.id.save)).perform(click())
                settle()
                assertTrue(repo.habits.value.first { it.id == id }.completedDates.isEmpty())
            }
        } finally {
            repo.deleteHabit(id)
        }
    }

    @Test
    fun editorPickerStagesSelectionAndSurvivesRecreationWithoutSavingOnCancel() {
        launch().use { s ->
            go(s, R.id.habitEditFragment)
            s.onActivity { a ->
                ViewModelProvider(a)[HabitEditorViewModel::class.java].newHabit(HabitType.REGULAR)
            }
            settle()
            onView(withId(R.id.goalType)).perform(click())
            settle()
            pickerValue(s, 2)
            s.recreate()
            settle()
            capture("goal-type-picker")
            onView(allOf(withId(R.id.cancel), isDisplayed())).perform(click())
            settle()
            s.onActivity { a ->
                assertEquals(
                    HabitGoal.OFF,
                    ViewModelProvider(a)[HabitEditorViewModel::class.java].draft.value!!.goalType,
                )
            }
            onView(withId(R.id.goalType)).perform(click())
            settle()
            pickerValue(s, 2)
            onView(allOf(withId(R.id.save), isDisplayed())).perform(click())
            settle()
            s.onActivity { a ->
                assertEquals(
                    HabitGoal.DURATION,
                    ViewModelProvider(a)[HabitEditorViewModel::class.java].draft.value!!.goalType,
                )
            }
            onView(withId(R.id.goalValue)).perform(click())
            settle()
            capture("duration-picker")
            onView(allOf(withId(R.id.cancel), isDisplayed())).perform(click())
            settle()
            onView(withId(R.id.back)).perform(click())
            settle()
            capture("discard-confirmation")
            onView(withId(R.id.confirm)).perform(click())
        }
    }

    @Test
    fun celebrationAndCalendarRestoreWithoutRecording(): Unit = runBlocking {
        val repo = GlobalContext.get().get<LocalHabitRepository>()
        val before = repo.habits.value
        launch().use { s ->
            go(s, R.id.habitHomeFragment)
            s.onActivity { a ->
                HabitCelebrationDialog()
                    .apply { arguments = bundleOf("streak" to 1) }
                    .showOnce(host(a).childFragmentManager, "dayCompleted")
            }
            settle()
            capture("all-cleared")
            s.recreate()
            settle()
            onView(withText(R.string.hd_all_cleared)).check(matches(isDisplayed()))
            onView(withId(R.id.keepGoing)).perform(click())
            settle()
            s.onActivity { a ->
                HabitCelebrationDialog()
                    .apply { arguments = bundleOf("streak" to 4) }
                    .showOnce(host(a).childFragmentManager, "dayCompleted")
            }
            settle()
            capture("streak-celebration")
            onView(withId(R.id.keepGoing)).perform(click())
            settle()
            onView(withId(R.id.date)).perform(click())
            settle()
            capture("today-date-picker")
            onView(allOf(withId(R.id.cancel), isDisplayed())).perform(click())
            settle()
            assertEquals(before, repo.habits.value)
        }
    }

    @Test
    fun settingsPickersAndDeleteDataCancelWithoutChangingSettings(): Unit = runBlocking {
        val repo = GlobalContext.get().get<LocalHabitRepository>()
        val settings = GlobalContext.get().get<HabitSettingsRepository>()
        val before = settings.settings.value
        val habits = repo.habits.value
        launch().use { s ->
            go(s, R.id.habitGeneralFragment)
            onView(withText(R.string.ref_first_day)).perform(click())
            settle()
            capture("week-start-picker")
            onView(allOf(withId(R.id.cancel), isDisplayed())).perform(click())
            settle()
            onView(withText(R.string.ref_delete_data)).perform(click())
            settle()
            capture("delete-app-data-confirmation")
            s.recreate()
            settle()
            onView(withId(R.id.cancel)).perform(click())
            settle()
            go(s, R.id.habitTimePeriodsFragment)
            onView(withText(R.string.habit_morning)).perform(click())
            settle()
            capture("time-picker")
            onView(allOf(withId(R.id.cancel), isDisplayed())).perform(click())
            assertEquals(before, settings.settings.value)
            assertEquals(habits, repo.habits.value)
        }
    }

    @Test
    fun noteAndRecordDialogsRestoreDraftAndCancelWithoutWriting(): Unit = runBlocking {
        val repo = GlobalContext.get().get<LocalHabitRepository>()
        val id = "dialog_note_${UUID.randomUUID()}"
        val today = LocalDate.now().toString()
        try {
            repo.saveHabit(
                Habit(
                    id,
                    "Dialog note fixture",
                    created = today,
                    goalType = HabitGoal.REPETITIONS,
                    goal = 8,
                )
            )
            val before = repo.habits.value
            launch().use { s ->
                go(s, R.id.habitHomeFragment)
                s.onActivity { a ->
                    HabitRecordDialog()
                        .apply { arguments = bundleOf("habitId" to id, "date" to today) }
                        .showOnce(a.supportFragmentManager, "habitRecord")
                }
                settle()
                capture("record-dialog")
                androidx.test.espresso.Espresso.pressBack()
                settle()
                s.onActivity { a ->
                    HabitNoteDialog()
                        .apply { arguments = bundleOf("habitId" to id, "date" to today) }
                        .showOnce(a.supportFragmentManager, "habitNote")
                }
                settle()
                onView(withId(R.id.note)).perform(replaceText("Unsaved test note"))
                s.onActivity { a ->
                    (a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)
                            as android.view.inputmethod.InputMethodManager)
                        .hideSoftInputFromWindow(a.currentFocus?.windowToken, 0)
                }
                settle()
                s.recreate()
                settle()
                onView(withId(R.id.note)).check(matches(withText("Unsaved test note")))
                capture("note-dialog")
                onView(withId(R.id.cancel)).perform(click())
                settle()
                onView(
                        allOf(
                            withId(R.id.more),
                            hasSibling(hasDescendant(withText("Dialog note fixture"))),
                        )
                    )
                    .perform(click())
                settle()
                onView(withText(R.string.ch_take_off)).perform(click())
                settle()
                capture("day-off-confirmation")
                onView(withId(R.id.cancel)).perform(click())
                settle()
                assertEquals(before, repo.habits.value)
            }
        } finally {
            repo.deleteHabit(id)
        }
    }
}
