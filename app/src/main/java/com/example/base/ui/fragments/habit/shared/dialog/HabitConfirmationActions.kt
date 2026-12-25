package com.example.base.ui.fragments.habit.shared.dialog

import androidx.core.os.bundleOf
import com.example.base.R
import com.example.base.domain.habit.Habit
import com.example.base.ui.base.ui.BaseFragment

internal fun BaseFragment<*>.confirmHabitDeletion(habit: Habit) {
    HabitDialogs.confirm(
        this,
        "deleteHabit",
        R.string.ri_delete_confirm,
        if (habit.completedDates.isEmpty() && habit.progress.isEmpty()) R.string.ri_delete_empty else R.string.ri_delete_recorded,
        R.string.ref_delete,
        true,
        androidx.core.os.bundleOf("habitId" to habit.id)
    )
}

internal fun BaseFragment<*>.confirmHabitReset(habit: Habit) {
    HabitDialogs.confirm(
        this,
        "resetHabit",
        R.string.hd_reset_title,
        R.string.hd_reset_message,
        destructive = true,
        data = bundleOf("habitId" to habit.id)
    )
}
