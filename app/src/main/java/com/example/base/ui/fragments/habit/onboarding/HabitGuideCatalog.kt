package com.example.base.ui.fragments.habit.onboarding

import com.example.base.ui.fragments.habit.catalog.HabitPreset
import com.example.base.ui.fragments.habit.catalog.HabitPresetCatalog

/** Plain preset ids/goal-page flags from the reference guide, grouped by its primary target. */
internal object HabitGuideCatalog {
    private val groups = listOf(
        listOf(10021, 10083, 10013, 10020, 10015, 10026, 10022, 10006),
        listOf(10026, 10021, 10015, 10027, 10077, 10028, 10037, 10024),
        listOf(10025, 10043, 10039, 10028, 10084, 10048, 10046, 10079),
        listOf(10007, 10006, 10002, 10003, 10001, 10026, 10005, 10008),
        listOf(10037, 10086, 10035, 10034, 10075, 10030, 10036, 10042),
        listOf(10056, 10074, 10027, 10023, 10038, 10025, 10087, 10018)
    )
    val colors = listOf(0, 3, 1, 2, 5, 7, 6, 4)
    fun colorFor(target: Int, presetId: Int) =
        colors[suggestions(target).indexOfFirst { it.id == presetId }.coerceAtLeast(0)]

    private val timeGoals = setOf(10020, 10015, 10026, 10006, 10025, 10002)
    fun suggestions(target: Int) =
        groups[target.coerceIn(0, 5)].mapNotNull(HabitPresetCatalog.byId::get)

    fun needsTimeGoal(preset: HabitPreset?) = preset?.id in timeGoals
}
