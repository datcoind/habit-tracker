package com.example.base.ui.fragments.habit.profile

import com.example.base.BuildConfig
import com.example.base.R
import com.example.base.firebase.RemoteConfigCache
import com.example.base.ui.base.extension.collect
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogs
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.settings.ReferenceSettingsFragment
import org.koin.androidx.viewmodel.ext.android.viewModel

class HabitProfileFragment : ReferenceSettingsFragment(R.string.ref_profile_title, true) {
    private val premium: com.example.base.ui.fragments.habit.premium.PremiumViewModel by viewModel()

    override fun addObservers() {
        super.addObservers()
        collect(premium.active) { renderRows() }
    }

    override fun renderRows() {
        submit(
            buildList {
                add(ReferenceRow.Heading("", "top"))
                add(
                    ReferenceRow.Setting(
                        "backup",
                        getString(R.string.ref_backup),
                        getString(R.string.ref_backup_sub),
                    )
                )
                if (RemoteConfigCache.isShowPremium) {
                    add(ReferenceRow.Premium(premium.active.value))
                }
                add(ReferenceRow.Heading("", "group1"))
                add(
                    ReferenceRow.Setting(
                        "notification",
                        getString(R.string.ref_notification),
                        icon = R.drawable.ref_ic_icon_me_notification,
                        group = 1,
                    )
                )
                add(
                    ReferenceRow.Setting(
                        "general",
                        getString(R.string.ref_general),
                        icon = R.drawable.ref_ic_icon_me_general,
                        group = 2,
                    )
                )
                add(
                    ReferenceRow.Setting(
                        "language",
                        getString(R.string.ref_languages),
                        icon = R.drawable.ref_ic_icon_me_language,
                        group = 3,
                    )
                )
                add(ReferenceRow.Heading("", "group2"))
                add(
                    ReferenceRow.Setting(
                        "share",
                        getString(R.string.ref_share),
                        icon = R.drawable.ref_ic_icon_me_share,
                        group = 1,
                    )
                )
                add(
                    ReferenceRow.Setting(
                        "rate",
                        getString(R.string.ref_rate),
                        icon = R.drawable.ref_ic_icon_me_rate,
                        group = 2,
                    )
                )
                add(
                    ReferenceRow.Setting(
                        "feedback",
                        getString(R.string.ref_feedback),
                        icon = R.drawable.ref_ic_icon_me_feedback,
                        group = 3,
                    )
                )
                add(ReferenceRow.Heading("", "ads"))
                add(
                    ReferenceRow.Setting(
                        "switch_ads",
                        getString(R.string.ads_switch_network),
                        icon = R.drawable.ref_ic_icon_me_general,
                    )
                )
                add(
                    ReferenceRow.Heading(
                        getString(R.string.ref_version, BuildConfig.VERSION_NAME),
                        "version",
                    )
                )
            }
        )
    }

    override fun onRow(key: String) {
        when (key) {
            "switch_ads" -> go(R.id.adNetworkFragment)
            "premium" -> go(R.id.premiumFragment)
            "backup" -> go(R.id.habitBackupFragment)
            "notification" -> go(R.id.habitNotificationFragment)
            "general" -> go(R.id.habitGeneralFragment)
            "language" -> go(R.id.habitLanguageFragment)
            "share" -> shareHabitApp()
            "rate" ->
                HabitDialogs.alert(
                    this,
                    "rate",
                    getString(R.string.ref_rate),
                    getString(R.string.ref_rating_note),
                )
            "feedback" -> go(R.id.habitFeedbackFragment)
        }
    }
}
