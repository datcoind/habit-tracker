package com.example.base.ui.fragments.habit.settings

import android.os.Bundle
import com.example.base.R
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogs
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.settings.ReferenceSettingsFragment

class HabitFeedbackFragment : ReferenceSettingsFragment(R.string.ref_feedback) {
    override fun renderRows() {
        submit(
            listOf(
                ReferenceRow.Heading("", "top"),
                ReferenceRow.Setting("note", getString(R.string.ref_feedback_note), arrow = false),
                ReferenceRow.Setting(
                    "edit",
                    getString(R.string.ref_feedback_hint),
                    icon = R.drawable.ref_ic_icon_me_feedback
                )
            )
        )
    }

    override fun onRow(key: String) {
        if (key == "edit") HabitDialogs.input(
            this,
            "feedback",
            R.string.ref_feedback,
            R.string.ref_feedback_hint
        )
    }

    override fun onHabitDialogResult(key: String, result: Bundle) {
        if (key == "feedback") settings.feedback(
            result.getString("text").orEmpty()
        ) { message(R.string.ref_feedback_saved) }
    }
}
