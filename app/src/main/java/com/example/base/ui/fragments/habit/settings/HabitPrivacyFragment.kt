package com.example.base.ui.fragments.habit.settings

import com.example.base.R
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.settings.ReferenceSettingsFragment

class HabitPrivacyFragment : ReferenceSettingsFragment(R.string.ref_privacy) {
    override fun renderRows() {
        submit(
            listOf(
                ReferenceRow.Heading("", "top"),
                ReferenceRow.Setting("privacy", getString(R.string.ref_local_only), arrow = false)
            )
        )
    }
}
