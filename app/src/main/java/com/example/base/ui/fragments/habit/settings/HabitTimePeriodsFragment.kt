package com.example.base.ui.fragments.habit.settings

import android.os.Bundle
import com.example.base.R
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.settings.ReferenceSettingsFragment

class HabitTimePeriodsFragment : ReferenceSettingsFragment(R.string.ref_periods) {
    override fun renderRows() {
        val p = model.profile.value
        val s = settings.settings.value
        submit(
            listOf(
                ReferenceRow.Heading("", "top"),
                ReferenceRow.Setting(
                    "wake",
                    getString(R.string.habit_morning),
                    time(p.wake),
                    group = 1,
                ),
                ReferenceRow.Setting(
                    "afternoon",
                    getString(R.string.habit_afternoon),
                    time(s.afternoon),
                    group = 2,
                ),
                ReferenceRow.Setting(
                    "evening",
                    getString(R.string.habit_evening),
                    time(s.evening),
                    group = 2,
                ),
                ReferenceRow.Setting(
                    "sleep",
                    getString(R.string.ref_end_day),
                    time(p.sleep),
                    group = 3,
                ),
            )
        )
    }

    override fun onRow(key: String) {
        val p = model.profile.value
        val s = settings.settings.value
        when (key) {
            "wake" -> chooseTime(key, R.string.habit_morning, p.wake)
            "sleep" ->
                chooseTime(
                    key,
                    R.string.ref_end_day,
                    p.sleep,
                )
            "afternoon" ->
                chooseTime(
                    key,
                    R.string.habit_afternoon,
                    s.afternoon,
                )
            "evening" -> chooseTime(key, R.string.habit_evening, s.evening)
        }
    }

    override fun onHabitDialogResult(key: String, result: Bundle) {
        val value = result.getInt("value")
        when (key) {
            "wake" -> model.saveProfile(model.profile.value.copy(wake = value)) {}
            "sleep" -> model.saveProfile(model.profile.value.copy(sleep = value)) {}
            "afternoon" -> settings.save(settings.settings.value.copy(afternoon = value))
            "evening" -> settings.save(settings.settings.value.copy(evening = value))
        }
    }
}
