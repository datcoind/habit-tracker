package com.example.base.ui.fragments.habit.settings

import android.os.Bundle
import androidx.navigation.navOptions
import com.example.base.BuildConfig
import com.example.base.R
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogs
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.settings.ReferenceSettingsFragment
import com.example.base.ui.navigation.habitNavigate

class HabitGeneralFragment : ReferenceSettingsFragment(R.string.ref_general) {
    override fun renderRows() {
        val day =
            if (settings.settings.value.firstDay == 7) R.string.ref_sunday else R.string.ref_monday
        submit(
            listOf(
                ReferenceRow.Heading("", "top"),
                ReferenceRow.Setting("periods", getString(R.string.ref_periods), group = 1),
                ReferenceRow.Setting(
                    "week",
                    getString(R.string.ref_first_day),
                    getString(day),
                    group = 3
                ),
                ReferenceRow.Heading("", "group"),
                ReferenceRow.Setting("privacy", getString(R.string.ref_privacy), group = 1),
                ReferenceRow.Setting(
                    "delete",
                    getString(R.string.ref_delete_data),
                    group = 3,
                    destructive = true
                )
            ) + if (BuildConfig.FLAVOR == "nextgen") listOf(
                ReferenceRow.Heading("", "ads"),
                ReferenceRow.Setting(
                    "ads_network",
                    getString(R.string.ads_network_title),
                    group = 3
                )
            ) else emptyList()
        )
    }

    override fun onRow(key: String) {
        when (key) {
            "ads_network" -> go(R.id.adNetworkFragment)
            "periods" -> go(R.id.habitTimePeriodsFragment)
            "week" -> HabitDialogs.choice(
                this,
                "week",
                R.string.ref_first_day,
                listOf(getString(R.string.ref_sunday), getString(R.string.ref_monday)),
                if (settings.settings.value.firstDay == 7) 0 else 1
            )

            "privacy" -> go(R.id.habitPrivacyFragment)
            "delete" -> HabitDialogs.confirm(
                this,
                "deleteAll",
                R.string.ref_delete,
                R.string.ref_delete_confirm,
                R.string.ref_delete,
                true
            )
        }
    }

    override fun onHabitDialogResult(key: String, result: Bundle) {
        when (key) {
            "week" -> settings.save(settings.settings.value.copy(firstDay = if (result.getInt("value") == 0) 7 else 1))
            "deleteAll" -> settings.clearAll {
                if (isBindingActive) habitNavigate(
                    R.id.introFragment,
                    null,
                    navOptions { popUpTo(R.id.habit_graph) { inclusive = true } })
            }
        }
    }

}
