package com.example.base.ui.fragments.habit.settings

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import com.example.base.R
import com.example.base.ui.fragments.habit.shared.dialog.HabitDialogs
import com.example.base.ui.fragments.habit.shared.list.ReferenceRow
import com.example.base.ui.fragments.habit.shared.settings.ReferenceSettingsFragment

class HabitNotificationFragment : ReferenceSettingsFragment(R.string.ref_notification) {
    private var pendingIndex = 0
    private val permission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted)
                setEnabled(
                    pendingIndex,
                    true,
                )
            else renderRows()
        }

    override fun renderRows() {
        val titles =
            listOf(
                R.string.ref_global_reminders,
                R.string.ref_morning_habits,
                R.string.ref_afternoon_habits,
                R.string.ref_evening_habits,
            )
        submit(
            buildList {
                add(ReferenceRow.Heading(getString(R.string.ref_global_reminders)))
                settings.settings.value.reminders.forEachIndexed { i, p ->
                    add(ReferenceRow.Reminder(i, getString(titles[i]), p.minute, p.days, p.enabled))
                }
                add(ReferenceRow.Setting("system", getString(R.string.ref_system_settings)))
                add(
                    ReferenceRow.Setting(
                        "note",
                        getString(R.string.ref_reminder_note),
                        arrow = false,
                    )
                )
            }
        )
    }

    private fun setEnabled(index: Int, enabled: Boolean) {
        val s = settings.settings.value
        settings.save(
            s.copy(
                reminders =
                    s.reminders.mapIndexed { i, p ->
                        if (i == index) p.copy(enabled = enabled) else p
                    }
            )
        )
    }

    override fun onRow(key: String) {
        if (key == "system") {
            startActivity(
                if (android.os.Build.VERSION.SDK_INT >= 26)
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(
                            Settings.EXTRA_APP_PACKAGE,
                            requireContext().packageName,
                        )
                else
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        ("package:" + requireContext().packageName).toUri(),
                    )
            )
            return
        }
        val index = key.substringAfter(':', "-1").toIntOrNull() ?: return
        val s = settings.settings.value
        val reminder = s.reminders.getOrNull(index) ?: return
        when (key.substringBefore(':')) {
            "reminderToggle" -> {
                if (
                    !reminder.enabled &&
                        android.os.Build.VERSION.SDK_INT >= 33 &&
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            requireContext(),
                            android.Manifest.permission.POST_NOTIFICATIONS,
                        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    pendingIndex = index
                    permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                } else setEnabled(index, !reminder.enabled)
            }

            "reminderTime" ->
                chooseTime(
                    "reminderTime:$index",
                    R.string.ref_notification,
                    reminder.minute,
                )

            "reminderDays" -> {
                val names =
                    (1..7)
                        .map {
                            java.time.DayOfWeek.of(it)
                                .getDisplayName(
                                    java.time.format.TextStyle.FULL,
                                    java.util.Locale.getDefault(),
                                )
                        }
                        .toTypedArray()
                var mask = reminder.days
                HabitDialogs.multiple(
                    this,
                    "reminderDays:$index",
                    R.string.hd_reminder_days,
                    names.toList(),
                    mask,
                )
            }
        }
    }

    override fun onHabitDialogResult(key: String, result: Bundle) {
        val index = key.substringAfter(':', "-1").toIntOrNull() ?: return
        val s = settings.settings.value
        if (index !in s.reminders.indices) return
        settings.save(
            s.copy(
                reminders =
                    s.reminders.mapIndexed { i, p ->
                        if (i != index) p
                        else if (key.startsWith("reminderTime:"))
                            p.copy(minute = result.getInt("value"))
                        else p.copy(days = result.getInt("value"))
                    }
            )
        )
    }
}
