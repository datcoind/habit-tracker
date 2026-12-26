package com.example.base.ui.fragments.habit

import androidx.core.os.bundleOf
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.fragment.NavHostFragment
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.platform.app.InstrumentationRegistry
import androidx.viewpager2.widget.ViewPager2
import com.example.base.R
import com.example.base.domain.habit.*
import com.example.base.ui.activities.MainActivity
import com.example.base.ui.fragments.habit.appearance.HabitArtwork
import com.example.base.ui.fragments.habit.appearance.HabitIconGroups
import com.example.base.ui.fragments.habit.catalog.HabitPresetCatalog
import com.example.base.ui.fragments.habit.editor.HabitEditorViewModel
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

/** These checks only open drafts. They never save a habit or clear user preferences. */
class HabitCatalogFlowTest {
    @Test
    fun allCategoriesAndPresetsHaveCompleteResourcesAndRestorableDrafts() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap =
            android.graphics.Bitmap.createBitmap(
                800,
                ((205 + 9) / 10) * 90,
                android.graphics.Bitmap.Config.ARGB_8888,
            )
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.DKGRAY)
        val paint =
            android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 14f
            }
        (1..205).forEach { id ->
            val x = ((id - 1) % 10) * 80
            val y = ((id - 1) / 10) * 90
            context.getDrawable(HabitArtwork.icon(id))!!.apply {
                setBounds(x + 16, y + 8, x + 64, y + 56)
                draw(canvas)
            }
            canvas.drawText(id.toString(), x + 25f, y + 80f, paint)
        }
        java.io.File(context.getExternalFilesDir(null), "icon-contact.png").outputStream().use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
        val catalog = HabitPresetCatalog
        assertEquals(9, HabitIconGroups.groups.size)
        assertEquals((1..205).toList(), HabitIconGroups.groups.first())
        HabitIconGroups.groups.forEach { group ->
            assertEquals(group.size, group.distinct().size)
            assertTrue(group.all { it in 1..205 })
        }
        assertEquals(18, catalog.categories.size)
        assertEquals(102, catalog.presets.size)
        assertEquals(
            listOf(12, 13, 11, 15, 11, 8, 7, 10, 8, 11, 14, 8, 12, 8, 6, 7, 5, 11),
            catalog.categories.map { it.presets.size },
        )
        assertEquals(catalog.byId.keys, catalog.categories.flatMap { it.presets }.toSet())
        catalog.categories.forEach { category ->
            assertTrue(context.getString(category.name).isNotBlank())
            assertTrue(context.getString(category.description).isNotBlank())
            assertNotNull(context.getDrawable(HabitArtwork.icon(category.icon)))
        }
        catalog.presets.forEach { preset ->
            val name = context.getString(preset.name)
            assertTrue(name.isNotBlank())
            assertTrue(context.getString(preset.description).isNotBlank())
            assertNotNull(context.getDrawable(HabitArtwork.icon(preset.icon)))
            val state = SavedStateHandle()
            val editor = HabitEditorViewModel(state)
            editor.fromPreset(preset, name, 0)
            val draft = editor.draft.value!!.validated()
            assertEquals(preset.icon, draft.icon)
            assertEquals(preset.dayPart, draft.dayPart)
            assertEquals(preset.type, draft.type)
            assertEquals(preset.goalType, draft.goalType)
            assertEquals(draft, HabitEditorViewModel(state).draft.value)
        }
    }

    @Test
    fun weekSwipeTodayReturnCategoryNavigationAndRecreationWork() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var originalPage = 0
            scenario.onActivity { activity ->
                originalPage = activity.findViewById<ViewPager2>(R.id.week).currentItem
            }
            onView(withId(R.id.week)).perform(swipeLeft())
            scenario.onActivity { activity ->
                assertEquals(
                    originalPage + 1,
                    activity.findViewById<ViewPager2>(R.id.week).currentItem,
                )
            }
            onView(withId(R.id.backToToday)).perform(click())
            scenario.onActivity { activity ->
                assertEquals(originalPage, activity.findViewById<ViewPager2>(R.id.week).currentItem)
            }
            onView(withId(R.id.add)).perform(click())
            scenario.onActivity { activity ->
                assertEquals(
                    18,
                    activity.findViewById<RecyclerView>(R.id.presets).adapter!!.itemCount,
                )
            }
            for (category in HabitPresetCatalog.categories) {
                scenario.onActivity { activity ->
                    val host =
                        activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
                            as NavHostFragment
                    host.navController.navigate(
                        R.id.habitPresetsFragment,
                        bundleOf("category" to category.id, "type" to HabitType.REGULAR.name),
                    )
                }
                onView(withId(R.id.title)).check(matches(withText(category.name)))
                scenario.onActivity { activity ->
                    assertEquals(
                        category.presets.size,
                        activity.findViewById<RecyclerView>(R.id.list).adapter!!.itemCount,
                    )
                    (activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
                            as NavHostFragment)
                        .navController
                        .popBackStack()
                }
            }
            scenario.recreate()
            scenario.onActivity { activity ->
                assertEquals(
                    18,
                    activity.findViewById<RecyclerView>(R.id.presets).adapter!!.itemCount,
                )
            }
        }
    }
}
